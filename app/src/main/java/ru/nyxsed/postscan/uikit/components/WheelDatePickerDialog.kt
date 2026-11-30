package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.util.Constants.MAX_YEAR
import ru.nyxsed.postscan.core.util.Constants.MIN_YEAR
import ru.nyxsed.postscan.core.util.Constants.isValidDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar

private val ITEM_HEIGHT = 44.dp

/** Сколько значений барабана видно над и под выбранным */
private const val ITEMS_AROUND = 2

/** Самый ранний год в барабане, если исходная дата не старше */
private const val FIRST_WHEEL_YEAR = 2006

private fun daysInMonth(year: Int, month: Int): Int =
    GregorianCalendar(year, month - 1, 1).getActualMaximum(Calendar.DAY_OF_MONTH)

/**
 * Выбор даты барабанами: день, месяц и год прокручиваются независимо
 *
 * @param initialDate дата в формате "ddMMyyyy", если она неверна - берётся сегодняшняя
 */
@Composable
fun WheelDatePickerDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
) {
    val today = remember { Calendar.getInstance() }
    val isInitialValid = remember { initialDate.isValidDate() }

    var day by rememberSaveable {
        mutableIntStateOf(if (isInitialValid) initialDate.substring(0, 2).toInt() else today.get(Calendar.DAY_OF_MONTH))
    }
    var month by rememberSaveable {
        mutableIntStateOf(if (isInitialValid) initialDate.substring(2, 4).toInt() else today.get(Calendar.MONTH) + 1)
    }
    var year by rememberSaveable {
        mutableIntStateOf(if (isInitialValid) initialDate.substring(4).toInt() else today.get(Calendar.YEAR))
    }

    val years = remember {
        val first = minOf(FIRST_WHEEL_YEAR, year)
        val last = maxOf(today.get(Calendar.YEAR) + 1, year)
        (first.coerceAtLeast(MIN_YEAR)..last.coerceAtMost(MAX_YEAR)).toList()
    }
    val monthNames = remember {
        val format = SimpleDateFormat("LLL")
        List(12) { format.format(GregorianCalendar(2000, it, 1).time) }
    }
    val dayCount = daysInMonth(year, month)
    // 31-го числа нет в коротком месяце
    val shownDay = day.coerceAtMost(dayCount)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    modifier = Modifier.padding(bottom = 8.dp),
                    text = stringResource(R.string.pick_date),
                    style = MaterialTheme.typography.titleMedium
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    // подсветка выбранной строки
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ITEM_HEIGHT)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Wheel(
                            modifier = Modifier.weight(1f),
                            items = List(dayCount) { (it + 1).toString().padStart(2, '0') },
                            selectedIndex = shownDay - 1,
                            onSelected = { day = it + 1 }
                        )
                        Wheel(
                            modifier = Modifier.weight(1f),
                            items = monthNames,
                            selectedIndex = month - 1,
                            onSelected = { month = it + 1 }
                        )
                        Wheel(
                            modifier = Modifier.weight(1f),
                            items = years.map { it.toString() },
                            selectedIndex = years.indexOf(year).coerceAtLeast(0),
                            onSelected = { year = years[it] }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(
                        onClick = {
                            onDateSelected(
                                shownDay.toString().padStart(2, '0') + month.toString().padStart(2, '0') + year
                            )
                        }
                    ) {
                        Text(stringResource(R.string.confirm))
                    }
                }
            }
        }
    }
}

@Composable
private fun Wheel(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val scope = rememberCoroutineScope()
    val itemHeightPx = with(LocalDensity.current) { ITEM_HEIGHT.toPx() }
    val centerIndex by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex +
                if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) 1 else 0
        }
    }
    val currentOnSelected by rememberUpdatedState(onSelected)

    // значение меняет только прокрутка: так укорачивание списка дней не сбивает выбор
    LaunchedEffect(listState) {
        var wasScrolling = false
        snapshotFlow { listState.isScrollInProgress to centerIndex }
            .collect { (isScrolling, index) ->
                if (isScrolling || wasScrolling) currentOnSelected(index)
                wasScrolling = isScrolling
            }
    }

    LazyColumn(
        modifier = modifier.height(ITEM_HEIGHT * (ITEMS_AROUND * 2 + 1)),
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(listState),
        contentPadding = PaddingValues(vertical = ITEM_HEIGHT * ITEMS_AROUND),
    ) {
        items(items.size) { index ->
            val isSelected = index == centerIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ITEM_HEIGHT)
                    .clickable { scope.launch { listState.animateScrollToItem(index) } },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[index],
                    style = if (isSelected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    }
                )
            }
        }
    }
}
