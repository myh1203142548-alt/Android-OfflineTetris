package com.offline.tetris.data

/**
 * Pure-Kotlin RFC 8259 JSON serializer and parser.
 * Avoids android/org.json stubs so backup codec logic is 100% JVM unit-testable.
 */
object SimpleJson {

    fun stringify(value: Any?, pretty: Boolean = false): String {
        val sb = StringBuilder()
        writeValue(sb, value, pretty, depth = 0)
        return sb.toString()
    }

    fun parse(input: String): Any? {
        val parser = Parser(input)
        val result = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("JSON 包含多余内容（位置 ${parser.index}）")
        }
        return result
    }

    private fun writeValue(sb: StringBuilder, value: Any?, pretty: Boolean, depth: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int -> sb.append(value)
            is Long -> sb.append(value)
            is Number -> {
                val d = value.toDouble()
                require(d.isFinite()) { "JSON 不支持非有限数值" }
                sb.append(value.toString())
            }
            is String -> writeString(sb, value)
            is Map<*, *> -> writeObject(sb, value, pretty, depth)
            is List<*> -> writeArray(sb, value, pretty, depth)
            else -> throw IllegalArgumentException("不支持的 JSON 类型: ${value::class.simpleName}")
        }
    }

    private fun writeObject(sb: StringBuilder, map: Map<*, *>, pretty: Boolean, depth: Int) {
        if (map.isEmpty()) {
            sb.append("{}")
            return
        }
        sb.append('{')
        var first = true
        for ((k, v) in map) {
            require(k is String) { "JSON 对象键必须为字符串" }
            if (!first) sb.append(',')
            first = false
            if (pretty) {
                sb.append('\n')
                repeat(depth + 1) { sb.append("  ") }
            }
            writeString(sb, k)
            sb.append(if (pretty) ": " else ":")
            writeValue(sb, v, pretty, depth + 1)
        }
        if (pretty) {
            sb.append('\n')
            repeat(depth) { sb.append("  ") }
        }
        sb.append('}')
    }

    private fun writeArray(sb: StringBuilder, list: List<*>, pretty: Boolean, depth: Int) {
        if (list.isEmpty()) {
            sb.append("[]")
            return
        }
        sb.append('[')
        list.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            if (pretty) {
                sb.append('\n')
                repeat(depth + 1) { sb.append("  ") }
            }
            writeValue(sb, item, pretty, depth + 1)
        }
        if (pretty) {
            sb.append('\n')
            repeat(depth) { sb.append("  ") }
        }
        sb.append(']')
    }

    private fun writeString(sb: StringBuilder, str: String) {
        sb.append('"')
        for (ch in str) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val src: String) {
        var index: Int = 0
            private set

        fun isAtEnd(): Boolean = index >= src.length

        fun skipWhitespace() {
            while (index < src.length) {
                when (src[index]) {
                    ' ', '\t', '\n', '\r' -> index++
                    else -> return
                }
            }
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("JSON 提前结束")
            return when (src[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("无法解析的字符 '${src[index]}'（位置 $index）")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            index++ // skip '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (!isAtEnd() && src[index] == '}') {
                index++
                return map
            }
            while (true) {
                skipWhitespace()
                if (isAtEnd() || src[index] != '"') {
                    throw IllegalArgumentException("JSON 对象键缺少引号（位置 $index）")
                }
                val key = parseString()
                skipWhitespace()
                if (isAtEnd() || src[index] != ':') {
                    throw IllegalArgumentException("JSON 对象缺少冒号（位置 $index）")
                }
                index++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("JSON 对象未闭合")
                when (src[index]) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return map
                    }
                    else -> throw IllegalArgumentException("JSON 对象分隔符错误（位置 $index）")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            index++ // skip '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (!isAtEnd() && src[index] == ']') {
                index++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("JSON 数组未闭合")
                when (src[index]) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return list
                    }
                    else -> throw IllegalArgumentException("JSON 数组分隔符错误（位置 $index）")
                }
            }
        }

        private fun parseString(): String {
            index++ // skip '"'
            val sb = StringBuilder()
            while (index < src.length) {
                val ch = src[index++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (index >= src.length) throw IllegalArgumentException("JSON 转义字符未完成")
                        val esc = src[index++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (index + 4 > src.length) {
                                    throw IllegalArgumentException("JSON Unicode 转义不完整")
                                }
                                val hex = src.substring(index, index + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("无效的 Unicode 转义: \\u$hex")
                                sb.append(code.toChar())
                                index += 4
                            }
                            else -> throw IllegalArgumentException("无效的转义字符: \\$esc")
                        }
                    }
                    else -> {
                        if (ch.code < 0x20) {
                            throw IllegalArgumentException("JSON 字符串包含未转义控制字符")
                        }
                        sb.append(ch)
                    }
                }
            }
            throw IllegalArgumentException("JSON 字符串未闭合")
        }

        private fun expectLiteral(literal: String, value: Any?): Any? {
            if (src.startsWith(literal, startIndex = index)) {
                index += literal.length
                return value
            }
            throw IllegalArgumentException("无效字面量（位置 $index）")
        }

        private fun parseNumber(): Number {
            val start = index
            if (src[index] == '-') index++
            val intStart = index
            if (isAtEnd()) throw IllegalArgumentException("无效数字（位置 $start）")
            if (src[index] == '0') {
                index++
            } else if (src[index] in '1'..'9') {
                while (index < src.length && src[index] in '0'..'9') index++
            } else {
                throw IllegalArgumentException("无效数字（位置 $intStart）")
            }

            var isFloat = false
            if (index < src.length && src[index] == '.') {
                isFloat = true
                index++
                val fracStart = index
                while (index < src.length && src[index] in '0'..'9') index++
                if (index == fracStart) throw IllegalArgumentException("无效小数部分（位置 $fracStart）")
            }

            if (index < src.length && (src[index] == 'e' || src[index] == 'E')) {
                isFloat = true
                index++
                if (index < src.length && (src[index] == '+' || src[index] == '-')) index++
                val expStart = index
                while (index < src.length && src[index] in '0'..'9') index++
                if (index == expStart) throw IllegalArgumentException("无效指数部分（位置 $expStart）")
            }

            val token = src.substring(start, index)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("数字溢出: $token")
            } else {
                token.toLongOrNull()
                    ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("整数溢出: $token")
            }
        }
    }
}
