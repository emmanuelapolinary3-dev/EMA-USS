package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.GeneratedTimetable
import com.example.ui.theme.JetBrainsMono

@Composable
fun SavedTimetablesScreen(
    savedTimetables: List<GeneratedTimetable>,
    onOpenTimetable: (GeneratedTimetable) -> Unit,
    onShareTimetable: (GeneratedTimetable) -> Unit,
    onDeleteTimetable: (String) -> Unit,
    onGoToGenerator: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (savedTimetables.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Maktaba ya Ratiba ni Tupu",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Ukizalisha ratiba na kubofya kitufe cha 'Hifadhi', itaonekana hapa kwa matumizi ya baadaye.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 340.dp)
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onGoToGenerator) {
                Text("Unda Ratiba Mpya")
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Ratiba Zilizohifadhiwa (${savedTimetables.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(savedTimetables, key = { it.id }) { timetable ->
            ElevatedCard(
                onClick = { onOpenTimetable(timetable) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_timetable_${timetable.id}"),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = timetable.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${timetable.startDate.formatShortWithYear()} – ${timetable.endDate.formatShortWithYear()}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Row {
                            IconButton(onClick = { onShareTimetable(timetable) }) {
                                Icon(Icons.Outlined.Share, contentDescription = "Shiriki ratiba")
                            }
                            IconButton(onClick = { onDeleteTimetable(timetable.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Futa ratiba")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { onOpenTimetable(timetable) },
                            label = { Text(timetable.examScope.labelSw) }
                        )
                        AssistChip(
                            onClick = { onOpenTimetable(timetable) },
                            label = { Text("${timetable.workingDaysCount} Siku • ${timetable.totalScheduledPapers} Karatasi") }
                        )
                    }
                }
            }
        }
    }
}
