package io.github.huig7.shi.ui.common

import androidx.compose.runtime.Composable
import java.time.LocalDate

/** 自定义区间沿用单日月历。再次点击同一天即可选单日。 */
@Composable
internal fun DateRangePickerSheet(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    CalendarDialog(initialStart, initialEnd, onDismiss, onConfirm)
}
