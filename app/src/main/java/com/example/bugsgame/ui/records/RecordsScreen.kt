package com.example.bugsgame.ui.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bugsgame.model.Difficulty
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.ScoreRecord
import com.example.bugsgame.ui.theme.BugsGameTheme
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

@Composable
fun RecordsRoute(
    modifier: Modifier = Modifier,
    viewModel: RecordsViewModel = koinViewModel(),
) {
    val records by viewModel.records.collectAsStateWithLifecycle()
    val players by viewModel.players.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    RecordsScreen(
        records = records,
        players = players,
        filter = filter,
        onPlayerFilterChanged = viewModel::onPlayerFilterChanged,
        onDifficultyFilterChanged = viewModel::onDifficultyFilterChanged,
        modifier = modifier,
    )
}

@Composable
fun RecordsScreen(
    records: List<ScoreRecord>,
    players: List<Player>,
    filter: RecordsFilter,
    onPlayerFilterChanged: (Long?) -> Unit,
    onDifficultyFilterChanged: (Difficulty?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Рекорды",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = "Лучший результат игрока на каждой сложности",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FilterBar(
            players = players,
            filter = filter,
            onPlayerFilterChanged = onPlayerFilterChanged,
            onDifficultyFilterChanged = onDifficultyFilterChanged,
        )

        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Пока нет сыгранных раундов",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(records, key = { it.id }) { record ->
                    RecordCard(record)
                }
            }
        }
    }
}

@Composable
private fun FilterBar(
    players: List<Player>,
    filter: RecordsFilter,
    onPlayerFilterChanged: (Long?) -> Unit,
    onDifficultyFilterChanged: (Difficulty?) -> Unit,
) {
    var playerMenuExpanded by remember { mutableStateOf(false) }
    val selectedPlayerName = players
        .firstOrNull { it.id == filter.playerId }
        ?.fio
        ?: "Все игроки"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                OutlinedButton(onClick = { playerMenuExpanded = true }) {
                    Text(selectedPlayerName)
                }
                DropdownMenu(
                    expanded = playerMenuExpanded,
                    onDismissRequest = { playerMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Все игроки") },
                        onClick = {
                            onPlayerFilterChanged(null)
                            playerMenuExpanded = false
                        },
                    )
                    players.forEach { player ->
                        DropdownMenuItem(
                            text = { Text(player.fio) },
                            onClick = {
                                onPlayerFilterChanged(player.id)
                                playerMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = filter.difficulty == null,
                    onClick = { onDifficultyFilterChanged(null) },
                    label = { Text("Все сложности") },
                )
            }
            items(Difficulty.entries) { difficulty ->
                FilterChip(
                    selected = filter.difficulty == difficulty,
                    onClick = { onDifficultyFilterChanged(difficulty) },
                    label = { Text(difficulty.title) },
                )
            }
        }
    }
}

@Composable
private fun RecordCard(record: ScoreRecord) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = record.playerName,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Очки: ${record.score}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Text(
                text = "${record.difficulty.title} · " +
                    "длительность ${record.durationSeconds} с",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text(
                text = "Попадания: ${record.hits} · " +
                    "Промахи: ${record.misses} · " +
                    "Точность: ${formatAccuracy(record.accuracyPercent)}",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text(
                text = formatDate(record.finishedAtEpochMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatAccuracy(value: Double?): String =
    if (value == null) "—" else String.format(Locale.US, "%.1f%%", value)

private fun formatDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DATE_FORMATTER)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun RecordsScreenPreview() {
    BugsGameTheme {
        RecordsScreen(
            records = listOf(
                ScoreRecord(
                    id = 1,
                    playerName = "Иван Иванов",
                    score = 42,
                    hits = 20,
                    misses = 3,
                    difficulty = Difficulty.MEDIUM,
                    durationSeconds = 60,
                    finishedAtEpochMillis = System.currentTimeMillis(),
                ),
            ),
            players = emptyList(),
            filter = RecordsFilter(),
            onPlayerFilterChanged = {},
            onDifficultyFilterChanged = {},
        )
    }
}
