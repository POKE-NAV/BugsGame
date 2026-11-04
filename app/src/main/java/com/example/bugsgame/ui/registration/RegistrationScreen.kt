package com.example.bugsgame.ui.registration

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.zodiacFor
import com.example.bugsgame.ui.theme.BugsGameTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RegistrationScreen(
    state: RegistrationUiState,
    onFioChanged: (String) -> Unit,
    onGenderChanged: (String) -> Unit,
    onCourseChanged: (String) -> Unit,
    onBirthDateChanged: (LocalDate?) -> Unit,
    onSave: () -> Unit,
    onSelectPlayer: (Player) -> Unit,
    onDeletePlayer: (Player) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showSummary by rememberSaveable { mutableStateOf(false) }
    var showPlayersDialog by rememberSaveable { mutableStateOf(false) }

    if (showPlayersDialog) {
        PlayersDialog(
            players = state.savedPlayers,
            activePlayerId = state.activePlayer?.id,
            onSelect = {
                onSelectPlayer(it)
                showPlayersDialog = false
            },
            onDelete = onDeletePlayer,
            onDismiss = { showPlayersDialog = false },
        )
    }

    if (showSummary) {
        RegistrationSummary(state = state, onBack = { showSummary = false })
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            state.activePlayer?.let { player ->
                Text(
                    text = "Сейчас играет: ${player.fio}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bugs game")
                TextField(
                    value = state.fio,
                    onValueChange = onFioChanged,
                    label = { Text("Фио") },
                    textStyle = TextStyle(fontFamily = FontFamily.Default)
                )
            }

            Column {
                RegistrationOptions.genders.forEach { gender ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = gender == state.gender,
                            onClick = { onGenderChanged(gender) }
                        )
                        Text(gender)
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = state.course,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Выберите курс") },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    RegistrationOptions.courses.forEach { course ->
                        DropdownMenuItem(
                            text = { Text(course) },
                            onClick = {
                                onCourseChanged(course)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Box {
                OutlinedTextField(
                    value = state.birthDate?.format(FORMATTER) ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Дата рождения") },
                    placeholder = { Text("dd.mm.yyyy") },
                    modifier = Modifier.fillMaxWidth()
                )

                Box(Modifier.matchParentSize().clickable { showDatePicker = true })

                if (showDatePicker) {
                    val currentYear = LocalDate.now().year

                    val datePickerState = rememberDatePickerState(
                        yearRange = 1900..currentYear,
                        selectableDates = object : SelectableDates {
                            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                                return utcTimeMillis <= System.currentTimeMillis()
                            }

                            override fun isSelectableYear(year: Int): Boolean {
                                return year <= currentYear
                            }
                        }
                    )

                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    onBirthDateChanged(
                                        datePickerState.selectedDateMillis?.let {
                                            Instant.ofEpochMilli(it)
                                                .atZone(ZoneOffset.UTC)
                                                .toLocalDate()
                                        }
                                    )
                                    showDatePicker = false
                                }
                            ) { Text("OK") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
                        }
                    ) {
                        DatePicker(state = datePickerState)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            state.error?.let { error ->
                Text(text = error, color = MaterialTheme.colorScheme.error)
            }
            state.message?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.primary)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            state.birthDate?.let { date ->
                val zodiac = zodiacFor(date)
                Image(
                    painter = painterResource(id = zodiac.resId),
                    contentDescription = zodiac.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (state.isSaving) "Сохранение…" else "Сохранить игрока")
            }
            OutlinedButton(
                onClick = { showPlayersDialog = true },
                enabled = state.savedPlayers.isNotEmpty(),
            ) {
                Text("Выбрать")
            }
            TextButton(onClick = { showSummary = true }) {
                Text("Сводка")
            }
        }
    }
}

@Composable
private fun RegistrationSummary(
    state: RegistrationUiState,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Регистрация")
        state.birthDate?.let { date ->
            val zodiac = zodiacFor(date)
            Image(
                painter = painterResource(id = zodiac.resId),
                contentDescription = zodiac.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
            )
            Text(zodiac.displayName)
        }
        Text("Фио: ${state.fio}")
        Text("Пол: ${state.gender}")
        Text("Курс: ${state.course}")
        Text("Дата рождения: ${state.birthDate?.format(FORMATTER) ?: ""}")
        Button(onClick = onBack) { Text("Назад") }
    }
}

@Composable
private fun PlayersDialog(
    players: List<Player>,
    activePlayerId: Long?,
    onSelect: (Player) -> Unit,
    onDelete: (Player) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите игрока") },
        text = {
            if (players.isEmpty()) {
                Text("Список пуст. Сохраните первого игрока.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(players, key = { it.id }) { player ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(player) }
                                .padding(8.dp),
                        ) {
                            Text(
                                text = if (player.id == activePlayerId) {
                                    "${player.fio} (выбран)"
                                } else {
                                    player.fio
                                },
                                fontWeight = FontWeight.Bold,
                            )
                            Text(player.course)
                            TextButton(onClick = { onDelete(player) }) {
                                Text("Удалить")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun RegistrationScreenPreview() {
    BugsGameTheme {
        RegistrationScreen(
            state = RegistrationUiState(fio = "Иван Иванов"),
            onFioChanged = {},
            onGenderChanged = {},
            onCourseChanged = {},
            onBirthDateChanged = {},
            onSave = {},
            onSelectPlayer = {},
            onDeletePlayer = {},
        )
    }
}
