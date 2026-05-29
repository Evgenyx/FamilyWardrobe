package com.example.familywardrobe.presentation.screens.calendar

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val logsForSelectedDate = viewModel.getLogsForSelectedDate()
    val sdfDate = remember { SimpleDateFormat("d MMMM yyyy", Locale("ru")) }
    val sdfMonth = remember { SimpleDateFormat("LLLL yyyy", Locale("ru")) }

    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Журнал носок") })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Заголовок месяца с навигацией
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                ) {
                    IconButton(onClick = {
                        currentMonth = (currentMonth.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                    }) {
                        Icon(Icons.Default.ChevronLeft, "Предыдущий месяц")
                    }

                    Text(
                        text = sdfMonth.format(currentMonth.time).replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                        },
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = {
                        currentMonth = (currentMonth.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    }) {
                        Icon(Icons.Default.ChevronRight, "Следующий месяц")
                    }
                }
            }

            // Дни недели
            item {
                Row(Modifier.fillMaxWidth()) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day ->
                        Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp)
                    }
                }
            }

            // Ячейки календаря
            item {
                val cal = currentMonth.clone() as Calendar
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val rows = ceil((firstDayOfWeek + daysInMonth) / 7.0).toInt()

                Column {
                    for (row in 0 until rows) {
                        Row(Modifier.fillMaxWidth()) {
                            for (col in 0..6) {
                                val dayNumber = row * 7 + col - firstDayOfWeek + 1
                                if (dayNumber in 1..daysInMonth) {
                                    val dayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNumber) }
                                    val dayTimestamp = dayCal.timeInMillis
                                    val isSelected = getStartOfDay(dayTimestamp) == getStartOfDay(uiState.selectedDate)
                                    val hasEvents = uiState.wearLogs.any {
                                        getStartOfDay(it.date) == getStartOfDay(dayTimestamp)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent
                                            )
                                            .clickable { viewModel.selectDate(dayTimestamp) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = dayNumber.toString(), fontSize = 14.sp)
                                            if (hasEvents) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(
                                                            MaterialTheme.colorScheme.primary,
                                                            shape = MaterialTheme.shapes.small
                                                        )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Записи за выбранную дату
            item {
                Text(
                    "Записи за ${sdfDate.format(Date(uiState.selectedDate))}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }

            if (logsForSelectedDate.isEmpty()) {
                item {
                    Text(
                        "Нет записей за этот день",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(logsForSelectedDate) { log ->
                val item = log.itemId?.let { uiState.items[it] }
                val outfit = log.outfitId?.let { uiState.outfits[it] }
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(300))
                ) {
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (outfit != null) Icons.Default.Dashboard else Icons.Default.Checkroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = outfit?.name ?: item?.name ?: "Неизвестно",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = if (outfit != null) "Наряд" else "Вещь",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getStartOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}