package com.fitbuddy.phoneapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Serializable
data class Session(
    val session_id: Int,
    val date: String,
    val title: String,
    val description: String,
    val user_id: String
)

@Composable
fun Calendar(
    sessions: List<Session>,
    onDayClick: (date: LocalDate, sessionId: Int?) -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }

    val plannedSessions = remember(sessions) {
        sessions.filter { session ->
            session.date >= LocalDate.now().toString()
        }
    }

    val internalOnDayClick = { date: LocalDate ->
        val sessionId = getSessionId(date, sessions)
        onDayClick(date, sessionId)
    }

    Column(modifier = Modifier.padding(16.dp)) {
        CalendarHeader(currentMonth = currentMonth, onMonthChange = { currentMonth = it })
        Spacer(modifier = Modifier.padding(vertical = 8.dp))
        DaysOfWeekHeader()
        Spacer(modifier = Modifier.padding(vertical = 4.dp))
        CalendarGrid(currentMonth = currentMonth, onDayClick = internalOnDayClick, sessions = sessions)
        Spacer(modifier = Modifier.padding(vertical = 4.dp))
        PlannedWorkouts(sessions = plannedSessions, onDayClick = internalOnDayClick)
    }
}

@Composable
private fun CalendarHeader(currentMonth: YearMonth, onMonthChange: (YearMonth) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { onMonthChange(currentMonth.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
        }
        Text(
            text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}",
            style = MaterialTheme.typography.headlineMedium
        )
        IconButton(onClick = { onMonthChange(currentMonth.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
        }
    }
}

@Composable
private fun DaysOfWeekHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CalendarGrid(currentMonth: YearMonth, onDayClick: (LocalDate) -> Unit, sessions: List<Session>) {
    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfMonth = currentMonth.atDay(1).dayOfWeek
    val paddingDays = (firstDayOfMonth.value - DayOfWeek.MONDAY.value + 7) % 7

    val workoutDates = remember(sessions) {
        sessions.mapNotNull {
            try {
                LocalDate.parse(it.date)
            } catch (e: Exception) {
                null
            }
        }.toSet()
    }

    val calendarDays = mutableListOf<LocalDate?>()
    for (i in 1..paddingDays) {
        calendarDays.add(null)
    }
    for (day in 1..daysInMonth) {
        calendarDays.add(currentMonth.atDay(day))
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(calendarDays) { date ->
            if (date != null) {
                val hasWorkout = date in workoutDates
                DayCell(date = date, onDayClick = onDayClick, hasWorkout = hasWorkout)
            } else {
                Box(modifier = Modifier.aspectRatio(1f))
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, onDayClick: (LocalDate) -> Unit, hasWorkout: Boolean) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .clickable { onDayClick(date) },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = if (date.month == YearMonth.now().month && date.year == YearMonth.now().year) {
                    if (date.dayOfMonth == LocalDate.now().dayOfMonth) MaterialTheme.colorScheme.primary else Color.Unspecified
                } else {
                    Color.Gray
                }
            )
            if (hasWorkout) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun PlannedWorkouts(sessions: List<Session>, onDayClick: (LocalDate) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Planned Workouts",
            style = MaterialTheme.typography.headlineMedium
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            items(
                items = sessions,
                key = { session -> session.session_id },
            ) { session ->
                Card(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { onDayClick(LocalDate.parse(session.date)) },
                    shape = RoundedCornerShape(16.dp),

                    ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = session.date,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = session.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

private fun getSessionId(date: LocalDate, sessions: List<Session>): Int? {
    val userId = "ddfa087e-81cb-4474-bf9f-acb72786f92c"
    return sessions.find { it.date == date.toString() && it.user_id == userId }?.session_id
}