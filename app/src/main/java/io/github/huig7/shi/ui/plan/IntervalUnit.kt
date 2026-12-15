package io.github.huig7.shi.ui.plan

internal val REMINDER_MINUTES = 5..(7 * 1440)
internal val GOAL_MINUTES = 1..1440

internal fun historyMinutes(millis: Long): Int =
    ((millis + 30_000L) / 60_000L).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()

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
