package com.offline.tetris.data

import com.offline.tetris.game.ActivePiece
import com.offline.tetris.game.GameConstants
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.SavedGameSnapshot
import com.offline.tetris.game.TetrominoType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object TetrisBackupCodec {
    private const val BACKUP_FORMAT = "offline_tetris_backup"
    private const val TRANSFER_PREFIX = "TETRIS1:"
    private const val MAX_DECOMPRESSED_BYTES = 2 * 1024 * 1024 // 2 MB cap against malformed bombs

    private const val BASE64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val BASE64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        BASE64_ALPHABET.forEachIndexed { idx, ch -> this[ch.code] = idx }
    }

    fun encodeToJson(payload: TetrisBackupPayload, pretty: Boolean = true): String {
        val dataMap = payloadDataToMap(payload)
        val canonicalData = SimpleJson.stringify(dataMap, pretty = false)
        val crcHex = computeCrc32Hex(canonicalData.toByteArray(Charsets.UTF_8))
        val envelope = linkedMapOf<String, Any?>(
            "format" to BACKUP_FORMAT,
            "schemaVersion" to BACKUP_SCHEMA_VERSION,
            "exportedAtMs" to payload.exportedAtMs,
            "appVersion" to payload.appVersion,
            "crc32" to crcHex,
            "data" to dataMap
        )
        return SimpleJson.stringify(envelope, pretty = pretty)
    }

    fun decodeFromJson(rawJson: String): Result<TetrisBackupPayload> = runCatching {
        val root = SimpleJson.parse(rawJson) as? Map<*, *>
            ?: throw IllegalArgumentException("备份文件格式无效")

        val format = root["format"] as? String
        if (format != BACKUP_FORMAT) {
            throw IllegalArgumentException("不是俄罗斯方块离线备份文件")
        }
        val schemaVersion = asLong(root["schemaVersion"])?.toInt()
            ?: throw IllegalArgumentException("备份文件缺少版本号")
        if (schemaVersion > BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("备份版本过新（v$schemaVersion），请先升级应用")
        }

        val dataMap = root["data"] as? Map<*, *>
            ?: throw IllegalArgumentException("备份文件缺少数据段")
        val expectedCrc = (root["crc32"] as? String)?.lowercase()
            ?: throw IllegalArgumentException("备份文件缺少校验码")

        val canonicalData = SimpleJson.stringify(dataMap, pretty = false)
        val actualCrc = computeCrc32Hex(canonicalData.toByteArray(Charsets.UTF_8))
        if (actualCrc != expectedCrc) {
            throw IllegalArgumentException("存档校验失败，文件可能已损坏或被修改")
        }

        val exportedAtMs = asLong(root["exportedAtMs"]) ?: 0L
        val appVersion = root["appVersion"] as? String ?: "1.0.0"
        val settings = parseSettings(dataMap["settings"] as? Map<*, *>)
        val highScores = parseHighScores(dataMap["highScores"] as? Map<*, *>)
        val matchHistory = parseMatchHistory(dataMap["matchHistory"] as? List<*>)
        val savedSnapshot = parseSnapshot(dataMap["savedSnapshot"] as? Map<*, *>)

        TetrisBackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMs = exportedAtMs,
            appVersion = appVersion,
            settings = settings,
            highScores = highScores,
            matchHistory = matchHistory,
            savedSnapshot = savedSnapshot
        )
    }

    fun encodeTransferCode(payload: TetrisBackupPayload): String {
        val compactJson = encodeToJson(payload, pretty = false).toByteArray(Charsets.UTF_8)
        val compressed = gzipCompress(compactJson)
        val crcValue = computeCrc32(compressed)
        val framed = ByteArray(4 + compressed.size)
        framed[0] = ((crcValue ushr 24) and 0xFF).toByte()
        framed[1] = ((crcValue ushr 16) and 0xFF).toByte()
        framed[2] = ((crcValue ushr 8) and 0xFF).toByte()
        framed[3] = (crcValue and 0xFF).toByte()
        compressed.copyInto(framed, destinationOffset = 4)
        return TRANSFER_PREFIX + base64Encode(framed)
    }

    fun decodeTransferCode(rawCode: String): Result<TetrisBackupPayload> = runCatching {
        val normalized = rawCode.filterNot { it.isWhitespace() }
        if (!normalized.startsWith(TRANSFER_PREFIX)) {
            throw IllegalArgumentException("迁移码格式无效，必须以 $TRANSFER_PREFIX 开头")
        }
        val b64 = normalized.removePrefix(TRANSFER_PREFIX)
        val framed = base64Decode(b64)
        if (framed.size <= 4) {
            throw IllegalArgumentException("迁移码内容不完整")
        }
        val expectedCrc =
            ((framed[0].toLong() and 0xFF) shl 24) or
                ((framed[1].toLong() and 0xFF) shl 16) or
                ((framed[2].toLong() and 0xFF) shl 8) or
                (framed[3].toLong() and 0xFF)
        val compressed = framed.copyOfRange(4, framed.size)
        val actualCrc = computeCrc32(compressed)
        if (actualCrc != expectedCrc) {
            throw IllegalArgumentException("迁移码校验失败，请确认是否完整复制")
        }
        val jsonBytes = gzipDecompress(compressed)
        decodeFromJson(jsonBytes.toString(Charsets.UTF_8)).getOrThrow()
    }

    fun mergePayloads(
        local: TetrisBackupPayload,
        incoming: TetrisBackupPayload,
        nowMs: Long
    ): TetrisBackupPayload {
        val localIds = local.matchHistory.mapTo(HashSet()) { it.id }
        val addedRecords = incoming.matchHistory.filter { it.id !in localIds }
        val mergedHistory = (local.matchHistory + addedRecords)
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMs }
            .take(MAX_MATCH_HISTORY)

        val sprintBest = listOfNotNull(
            local.highScores.sprintBestTimeMs,
            incoming.highScores.sprintBestTimeMs
        ).minOrNull()

        val mergedHighScores = HighScores(
            classicBestScore = maxOf(local.highScores.classicBestScore, incoming.highScores.classicBestScore),
            classicBestLines = maxOf(local.highScores.classicBestLines, incoming.highScores.classicBestLines),
            classicBestLevel = maxOf(local.highScores.classicBestLevel, incoming.highScores.classicBestLevel),
            sprintBestTimeMs = sprintBest,
            ultraBestScore = maxOf(local.highScores.ultraBestScore, incoming.highScores.ultraBestScore),
            totalGames = maxOf(
                local.highScores.totalGames + addedRecords.size,
                incoming.highScores.totalGames,
                mergedHistory.size
            ),
            totalLines = maxOf(
                local.highScores.totalLines + addedRecords.sumOf { it.lines },
                incoming.highScores.totalLines,
                mergedHistory.sumOf { it.lines }
            ),
            totalTetrises = maxOf(
                local.highScores.totalTetrises + addedRecords.sumOf { it.tetrises },
                incoming.highScores.totalTetrises,
                mergedHistory.sumOf { it.tetrises }
            )
        )

        return TetrisBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtMs = nowMs,
            appVersion = local.appVersion,
            settings = local.settings,
            highScores = mergedHighScores,
            matchHistory = mergedHistory,
            savedSnapshot = local.savedSnapshot ?: incoming.savedSnapshot
        )
    }

    fun encodeMatchHistoryJson(records: List<MatchRecord>): String {
        val list = records.map(::matchRecordToMap)
        return SimpleJson.stringify(list, pretty = false)
    }

    fun decodeMatchHistoryJson(raw: String): List<MatchRecord> = runCatching {
        val list = SimpleJson.parse(raw) as? List<*> ?: return emptyList()
        parseMatchHistory(list)
    }.getOrDefault(emptyList())

    fun base64Encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(BASE64_ALPHABET[(triple ushr 18) and 0x3F])
            sb.append(BASE64_ALPHABET[(triple ushr 12) and 0x3F])
            sb.append(if (i + 1 < bytes.size) BASE64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (i + 2 < bytes.size) BASE64_ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun base64Decode(text: String): ByteArray {
        if (text.isEmpty()) return ByteArray(0)
        if (text.length % 4 != 0) {
            throw IllegalArgumentException("Base64 长度无效")
        }
        val out = ByteArrayOutputStream((text.length * 3) / 4)
        var i = 0
        while (i < text.length) {
            val c0 = decodeB64Char(text[i])
            val c1 = decodeB64Char(text[i + 1])
            val pad2 = text[i + 2] == '='
            val pad3 = text[i + 3] == '='
            val c2 = if (pad2) 0 else decodeB64Char(text[i + 2])
            val c3 = if (pad3) 0 else decodeB64Char(text[i + 3])
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out.write((triple ushr 16) and 0xFF)
            if (!pad2) out.write((triple ushr 8) and 0xFF)
            if (!pad3) out.write(triple and 0xFF)
            i += 4
        }
        return out.toByteArray()
    }

    private fun decodeB64Char(ch: Char): Int {
        val code = ch.code
        val value = if (code < 128) BASE64_DECODE_TABLE[code] else -1
        if (value < 0) throw IllegalArgumentException("迁移码包含非法字符")
        return value
    }

    private fun payloadDataToMap(payload: TetrisBackupPayload): Map<String, Any?> {
        return linkedMapOf(
            "settings" to linkedMapOf(
                "soundEnabled" to payload.settings.soundEnabled,
                "hapticsEnabled" to payload.settings.hapticsEnabled,
                "showGhostPiece" to payload.settings.showGhostPiece,
                "touchGesturesEnabled" to payload.settings.touchGesturesEnabled,
                "startLevel" to payload.settings.startLevel,
                "theme" to payload.settings.theme.name
            ),
            "highScores" to linkedMapOf(
                "classicBestScore" to payload.highScores.classicBestScore,
                "classicBestLines" to payload.highScores.classicBestLines,
                "classicBestLevel" to payload.highScores.classicBestLevel,
                "sprintBestTimeMs" to payload.highScores.sprintBestTimeMs,
                "ultraBestScore" to payload.highScores.ultraBestScore,
                "totalGames" to payload.highScores.totalGames,
                "totalLines" to payload.highScores.totalLines,
                "totalTetrises" to payload.highScores.totalTetrises
            ),
            "matchHistory" to payload.matchHistory.map(::matchRecordToMap),
            "savedSnapshot" to payload.savedSnapshot?.let(::snapshotToMap)
        )
    }

    private fun matchRecordToMap(record: MatchRecord): Map<String, Any?> = linkedMapOf(
        "id" to record.id,
        "timestampMs" to record.timestampMs,
        "mode" to record.mode.name,
        "outcome" to record.outcome.name,
        "score" to record.score,
        "lines" to record.lines,
        "level" to record.level,
        "elapsedMs" to record.elapsedMs,
        "maxCombo" to record.maxCombo,
        "tetrises" to record.tetrises,
        "isNewRecord" to record.isNewRecord
    )

    private fun snapshotToMap(snapshot: SavedGameSnapshot): Map<String, Any?> = linkedMapOf(
        "mode" to snapshot.mode.name,
        "totalBoard" to snapshot.totalBoard.map { row -> row.map { it?.name } },
        "activePiece" to snapshot.activePiece?.let { p ->
            linkedMapOf(
                "type" to p.type.name,
                "rotation" to p.rotation,
                "row" to p.row,
                "col" to p.col
            )
        },
        "holdPiece" to snapshot.holdPiece?.name,
        "canHold" to snapshot.canHold,
        "bagQueue" to snapshot.bagQueue.map { it.name },
        "score" to snapshot.score,
        "lines" to snapshot.lines,
        "level" to snapshot.level,
        "startLevel" to snapshot.startLevel,
        "combo" to snapshot.combo,
        "maxCombo" to snapshot.maxCombo,
        "backToBack" to snapshot.backToBack,
        "tetrises" to snapshot.tetrises,
        "elapsedMs" to snapshot.elapsedMs,
        "remainingMs" to snapshot.remainingMs
    )

    private fun parseSettings(map: Map<*, *>?): UserSettings {
        if (map == null) return UserSettings()
        val themeName = map["theme"] as? String
        val theme = GameTheme.entries.firstOrNull { it.name == themeName } ?: GameTheme.CYBER_DARK
        return UserSettings(
            soundEnabled = map["soundEnabled"] as? Boolean ?: true,
            hapticsEnabled = map["hapticsEnabled"] as? Boolean ?: true,
            showGhostPiece = map["showGhostPiece"] as? Boolean ?: true,
            touchGesturesEnabled = map["touchGesturesEnabled"] as? Boolean ?: true,
            startLevel = (asLong(map["startLevel"])?.toInt() ?: 1).coerceIn(1, 15),
            theme = theme
        )
    }

    private fun parseHighScores(map: Map<*, *>?): HighScores {
        if (map == null) return HighScores()
        return HighScores(
            classicBestScore = (asLong(map["classicBestScore"]) ?: 0L).coerceAtLeast(0L),
            classicBestLines = (asLong(map["classicBestLines"])?.toInt() ?: 0).coerceAtLeast(0),
            classicBestLevel = (asLong(map["classicBestLevel"])?.toInt() ?: 1).coerceAtLeast(1),
            sprintBestTimeMs = asLong(map["sprintBestTimeMs"])?.takeIf { it > 0L },
            ultraBestScore = (asLong(map["ultraBestScore"]) ?: 0L).coerceAtLeast(0L),
            totalGames = (asLong(map["totalGames"])?.toInt() ?: 0).coerceAtLeast(0),
            totalLines = (asLong(map["totalLines"])?.toInt() ?: 0).coerceAtLeast(0),
            totalTetrises = (asLong(map["totalTetrises"])?.toInt() ?: 0).coerceAtLeast(0)
        )
    }

    private fun parseMatchHistory(list: List<*>?): List<MatchRecord> {
        if (list == null) return emptyList()
        return list.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val modeName = m["mode"] as? String ?: return@mapNotNull null
            val mode = GameMode.entries.firstOrNull { it.name == modeName } ?: return@mapNotNull null
            val outcomeName = m["outcome"] as? String ?: GameStatus.GAME_OVER.name
            val outcome = GameStatus.entries.firstOrNull { it.name == outcomeName } ?: GameStatus.GAME_OVER
            MatchRecord(
                id = id,
                timestampMs = asLong(m["timestampMs"]) ?: 0L,
                mode = mode,
                outcome = outcome,
                score = (asLong(m["score"]) ?: 0L).coerceAtLeast(0L),
                lines = (asLong(m["lines"])?.toInt() ?: 0).coerceAtLeast(0),
                level = (asLong(m["level"])?.toInt() ?: 1).coerceAtLeast(1),
                elapsedMs = (asLong(m["elapsedMs"]) ?: 0L).coerceAtLeast(0L),
                maxCombo = (asLong(m["maxCombo"])?.toInt() ?: 0).coerceAtLeast(0),
                tetrises = (asLong(m["tetrises"])?.toInt() ?: 0).coerceAtLeast(0),
                isNewRecord = m["isNewRecord"] as? Boolean ?: false
            )
        }
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMs }
            .take(MAX_MATCH_HISTORY)
    }

    private fun parseSnapshot(map: Map<*, *>?): SavedGameSnapshot? {
        if (map == null) return null
        return runCatching {
            val mode = GameMode.valueOf(map["mode"] as String)
            val rawBoard = map["totalBoard"] as List<*>
            if (rawBoard.size != GameConstants.TOTAL_ROWS) return null
            val board = rawBoard.map { rawRow ->
                val r = rawRow as List<*>
                if (r.size != GameConstants.BOARD_COLS) return null
                r.map { cell ->
                    if (cell == null) null else TetrominoType.valueOf(cell as String)
                }
            }
            val activePiece = (map["activePiece"] as? Map<*, *>)?.let { p ->
                ActivePiece(
                    type = TetrominoType.valueOf(p["type"] as String),
                    rotation = asLong(p["rotation"])!!.toInt(),
                    row = asLong(p["row"])!!.toInt(),
                    col = asLong(p["col"])!!.toInt()
                )
            }
            val holdPiece = (map["holdPiece"] as? String)?.let { TetrominoType.valueOf(it) }
            val bagQueue = (map["bagQueue"] as List<*>).map { TetrominoType.valueOf(it as String) }
            SavedGameSnapshot(
                mode = mode,
                totalBoard = board,
                activePiece = activePiece,
                holdPiece = holdPiece,
                canHold = map["canHold"] as? Boolean ?: true,
                bagQueue = bagQueue,
                score = asLong(map["score"]) ?: 0L,
                lines = asLong(map["lines"])?.toInt() ?: 0,
                level = asLong(map["level"])?.toInt() ?: 1,
                startLevel = asLong(map["startLevel"])?.toInt() ?: 1,
                combo = asLong(map["combo"])?.toInt() ?: -1,
                maxCombo = asLong(map["maxCombo"])?.toInt() ?: 0,
                backToBack = map["backToBack"] as? Boolean ?: false,
                tetrises = asLong(map["tetrises"])?.toInt() ?: 0,
                elapsedMs = asLong(map["elapsedMs"]) ?: 0L,
                remainingMs = asLong(map["remainingMs"]) ?: GameConstants.ULTRA_DURATION_MS
            )
        }.getOrNull()
    }

    private fun asLong(value: Any?): Long? = when (value) {
        is Long -> value
        is Int -> value.toLong()
        is Double -> value.toLong()
        else -> null
    }

    private fun computeCrc32(bytes: ByteArray): Long {
        val crc = CRC32()
        crc.update(bytes)
        return crc.value
    }

    private fun computeCrc32Hex(bytes: ByteArray): String {
        return computeCrc32(bytes).toString(16).padStart(8, '0')
    }

    private fun gzipCompress(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
            val buf = ByteArray(4096)
            var total = 0
            while (true) {
                val read = gzip.read(buf)
                if (read == -1) break
                total += read
                if (total > MAX_DECOMPRESSED_BYTES) {
                    throw IllegalArgumentException("备份数据解压后超出安全大小限制")
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }
}
