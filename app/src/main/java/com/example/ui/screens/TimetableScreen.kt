package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.*
import com.example.ui.SchedulerUiState
import com.example.ui.TimetableLevelFilter
import com.example.ui.theme.ALevelEmerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OLevelBlue
import com.example.ui.theme.PracticalAmber

@Composable
fun TimetableScreen(
    state: SchedulerUiState,
    onFilterChange: (TimetableLevelFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExamClick: (ScheduledExamItem) -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: (GeneratedTimetable) -> Unit,
    onGoToGenerator: () -> Unit,
    onQuickGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timetable = state.currentTimetable

    if (timetable == null) {
        EmptyTimetableState(
            onGoToGenerator = onGoToGenerator,
            onQuickGenerate = onQuickGenerate,
            modifier = modifier
        )
        return
    }

    val query = state.searchQuery.trim().lowercase()

    fun matchesFilter(item: ScheduledExamItem): Boolean {
        val levelOk = when (state.levelFilter) {
            TimetableLevelFilter.ALL -> true
            TimetableLevelFilter.O_LEVEL -> item.paper.level == EducationLevel.O_LEVEL
            TimetableLevelFilter.A_LEVEL -> item.paper.level == EducationLevel.A_LEVEL
            TimetableLevelFilter.PRACTICALS -> item.paper.isPractical
        }
        val queryOk = query.isEmpty() ||
            item.paper.subjectName.lowercase().contains(query) ||
            item.paper.subjectCode.lowercase().contains(query) ||
            item.roomAllocations.any {
                it.roomName.lowercase().contains(query) || it.invigilatorName.lowercase().contains(query)
            }
        return levelOk && queryOk
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Header Card
        item {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = timetable.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${timetable.startDate.formatShortWithYear()} – ${timetable.endDate.formatShortWithYear()} • ${timetable.examScope.labelSw}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onSaveClick,
                                modifier = Modifier.testTag("save_timetable_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdd,
                                    contentDescription = "Hifadhi Ratiba",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onShareClick(timetable) },
                                modifier = Modifier.testTag("share_timetable_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Shiriki Ratiba",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            value = "${timetable.workingDaysCount}",
                            label = "Siku za Kazi",
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            value = "${timetable.totalSlotsCount}",
                            label = "Vipindi",
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            value = "${timetable.totalScheduledPapers}",
                            label = "Karatasi",
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            value = "${timetable.skippedDays.size}",
                            label = "Zimerukwa",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Warnings & Validation Results
        items(timetable.warnings) { warning ->
            WarningBannerCard(warning = warning)
        }

        if (timetable.unscheduledPapers.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Karatasi Zilizokosa Nafasi (${timetable.unscheduledPapers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = timetable.unscheduledPapers.joinToString(", ") {
                                "${it.subjectName} (${it.level.shortLabel})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Search & Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Tafuta somo, chumba au msimamizi...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Futa utafutaji")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timetable_search_input")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TimetableLevelFilter.entries) { filter ->
                        FilterChip(
                            selected = state.levelFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.labelSw) },
                            leadingIcon = if (state.levelFilter == filter) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.testTag("filter_${filter.name}")
                        )
                    }
                }
            }
        }

        // Day-by-Day Cards
        items(timetable.days, key = { it.dayIndex }) { day ->
            val morningFiltered = day.morningExams.filter(::matchesFilter)
            val afternoonFiltered = day.afternoonExams.filter(::matchesFilter)

            if (morningFiltered.isNotEmpty() || afternoonFiltered.isNotEmpty() ||
                (state.levelFilter == TimetableLevelFilter.ALL && query.isEmpty())
            ) {
                DayScheduleCard(
                    day = day,
                    morningExams = morningFiltered,
                    afternoonExams = afternoonFiltered,
                    onExamClick = onExamClick
                )
            }
        }

        // Skipped Weekends & Holidays Section
        if (timetable.skippedDays.isNotEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventBusy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Siku Zilizorukwa (${timetable.skippedDays.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        timetable.skippedDays.forEach { skipped ->
                            Text(
                                text = "• ${skipped.date.formatShortWithYear()} — ${skipped.reasonSw}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (skipped.isHoliday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun DayScheduleCard(
    day: TimetableDay,
    morningExams: List<ScheduledExamItem>,
    afternoonExams: List<ScheduledExamItem>,
    onExamClick: (ScheduledExamItem) -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("day_card_${day.dayIndex}"),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Day Banner Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "SIKU ${day.dayIndex}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = day.date.formatSwahiliFull(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = "${morningExams.size + afternoonExams.size} mitihani",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 24h Advance Instructions Alert Banner for tomorrow's practicals
                if (day.advanceInstructionsDue.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = PracticalAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, PracticalAmber.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Science,
                                    contentDescription = null,
                                    tint = PracticalAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Advance Instructions (Saa 24 Kabla ya Practical)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PracticalAmber
                                )
                            }
                            day.advanceInstructionsDue.forEach { adv ->
                                Text(
                                    text = "• Andaa ${adv.labRequired} kwa ${adv.subjectName} (${adv.level.shortLabel}) kesho ${adv.practicalDate.formatShort()} — ${adv.shiftsSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Morning Session (08:00)
                SessionBlock(
                    session = SessionPeriod.MORNING,
                    exams = morningExams,
                    onExamClick = onExamClick
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Afternoon Session (14:00)
                SessionBlock(
                    session = SessionPeriod.AFTERNOON,
                    exams = afternoonExams,
                    onExamClick = onExamClick
                )
            }
        }
    }
}

@Composable
private fun SessionBlock(
    session: SessionPeriod,
    exams: List<ScheduledExamItem>,
    onExamClick: (ScheduledExamItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (session == SessionPeriod.MORNING) Icons.Outlined.WbSunny else Icons.Outlined.WbTwilight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "${session.labelSw.uppercase()} (${session.startTime})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (exams.isEmpty()) {
            Text(
                text = "Hakuna mtihani katika kipindi hiki",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        } else {
            exams.forEach { item ->
                ExamSlotTile(item = item, onClick = { onExamClick(item) })
            }
        }
    }
}

@Composable
private fun ExamSlotTile(
    item: ScheduledExamItem,
    onClick: () -> Unit
) {
    val badgeColor = when {
        item.paper.isPractical -> PracticalAmber
        item.paper.level == EducationLevel.A_LEVEL -> ALevelEmerald
        else -> OLevelBlue
    }
    val roomsText = item.roomAllocations.joinToString(", ") { it.roomName }
    val invigilatorsText = item.roomAllocations.map { it.invigilatorName }.distinct().joinToString(", ")

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_item_${item.paper.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor)
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.paper.level.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.paper.subjectCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• ${item.timeRange}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = item.paper.subjectName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Vyumba: $roomsText • Wasimamizi: $invigilatorsText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.practicalShifts.isNotEmpty()) {
                    Text(
                        text = "Mikondo ${item.practicalShifts.size}: ${item.practicalShifts.joinToString(" | ") { "${it.shiftCode} (${it.candidateCount})" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PracticalAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Angalia maelezo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WarningBannerCard(warning: SchedulerWarning) {
    val (bg, border, icon, tint) = when (warning.severity) {
        WarningSeverity.INFO -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f),
            Icons.Outlined.Verified,
            MaterialTheme.colorScheme.tertiary
        )
        WarningSeverity.WARNING -> Quad(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
            Icons.Outlined.Info,
            MaterialTheme.colorScheme.secondary
        )
        WarningSeverity.CRITICAL -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            Icons.Outlined.ErrorOutline,
            MaterialTheme.colorScheme.error
        )
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Column {
                Text(
                    text = warning.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = warning.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyTimetableState(
    onGoToGenerator: () -> Unit,
    onQuickGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_timetable),
            contentDescription = "Hakuna ratiba iliyozalishwa bado",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .aspectRatio(4f / 3f)
                .clip(MaterialTheme.shapes.large)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Hakuna Ratiba Bado",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Chagua tarehe ya mwanzo na mwisho kwenye kichupo cha 'Panga' au zalisha ratiba ya mfano (10–21 Agosti 2026) moja kwa moja.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 360.dp)
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onGoToGenerator) {
                Text("Nenda Kwenye Panga")
            }
            Button(
                onClick = onQuickGenerate,
                modifier = Modifier.testTag("empty_quick_generate_button")
            ) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Zalisha Mfano")
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
