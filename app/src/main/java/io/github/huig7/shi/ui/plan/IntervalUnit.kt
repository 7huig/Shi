package io.github.huig7.shi.ui.plan

enum class IntervalUnit(val label: String, val minutes: Int) {
    MINUTE("分钟", 1), HOUR("小时", 60), DAY("天", 1440);

    fun toMinutes(value: String): Int? = try {
        value.toBigDecimalOrNull()?.multiply(minutes.toBigDecimal())?.intValueExact()
    } catch (_: ArithmeticException) {
        null
    }

    companion object {
        fun forMinutes(value: Int): IntervalUnit = entries.last { value % it.minutes == 0 }
    }
}
