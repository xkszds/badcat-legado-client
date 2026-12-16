package io.legado.app.utils

object StringUtils {
    private val numbers = buildMap<Char, Int> {
        "零一二三四五六七八九十".forEachIndexed { i, c -> put(c, i) }
        "〇壹贰叁肆伍陆柒捌玖拾".forEachIndexed { i, c -> put(c, i) }
        put('两', 2); put('百', 100); put('佰', 100); put('千', 1000)
        put('仟', 1000); put('万', 10000); put('亿', 100000000)
    }
    fun fullToHalf(input: String): String {
        val chars = input.toCharArray()
        chars.indices.forEach { i ->
            when (chars[i].code) {
                12288 -> chars[i] = ' '
                in 65281..65374 -> chars[i] = (chars[i].code - 65248).toChar()
            }
        }
        return String(chars)
    }
    fun chineseNumToInt(value: String): Int {
        var result = 0; var tmp = 0; var billion = 0
        val chars = value.toCharArray()
        if (chars.size > 1 && value.matches("^[〇零一二三四五六七八九壹贰叁肆伍陆柒捌玖]$".toRegex())) {
            chars.indices.forEach { chars[it] = (48 + numbers.getValue(chars[it])).toChar() }
            return String(chars).toInt()
        }
        return runCatching {
            chars.forEachIndexed { i, c ->
                val n = numbers.getValue(c)
                when {
                    n == 100000000 -> { result += tmp; result *= n; billion = billion * 100000000 + result; result = 0; tmp = 0 }
                    n == 10000 -> { result += tmp; result *= n; tmp = 0 }
                    n >= 10 -> { if (tmp == 0) tmp = 1; result += n * tmp; tmp = 0 }
                    else -> tmp = if (i >= 2 && i == chars.size - 1 && numbers.getValue(chars[i - 1]) > 10) n * numbers.getValue(chars[i - 1]) / 10 else tmp * 10 + n
                }
            }
            result + tmp + billion
        }.getOrDefault(-1)
    }
    fun stringToInt(value: String?): Int {
        if (value == null) return -1
        val normalized = fullToHalf(value).replace("\\s+".toRegex(), "")
        return runCatching { normalized.toInt() }.getOrElse { chineseNumToInt(normalized) }
    }
}
