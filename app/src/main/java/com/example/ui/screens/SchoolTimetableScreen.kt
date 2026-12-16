package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.SwapValidationResult
import com.example.domain.model.*
import com.example.ui.SchoolGridViewMode
import com.example.ui.SchoolSubTab
import com.example.ui.SchoolTimetableUiState
import com.example.ui.theme.JetBrainsMono

@Composable
fun SchoolTimetableScreen(
    state: SchoolTimetableUiState,
    onSubTabSelect: (SchoolSubTab) -> Unit,
    onViewModeSelect: (SchoolGridViewMode) -> Unit,
    onClassSelect: (String) -> Unit,
    onTeacherSelect: (String) -> Unit,
    onRoomSelect: (String) -> Unit,
    onCardClick: (PlacedLessonCard) -> Unit,
    onMoveTargetClick: (Int, Int) -> Unit,
    onCancelMove: () -> Unit,
    validateMove: (PlacedLessonCard, Int, Int) -> SwapValidationResult,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    lessonsContent: @Composable () -> Unit,
    teachersContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Apple iOS-Inspired Header & Segmented Pill Control
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "School Timetables",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "aSc Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        state.timetable?.let { tt ->
                            Text(
                                text = "${tt.totalPlacedPeriods}/${tt.totalRequestedPeriods} vipindi vimepangwa • ${state.input.classes.size} madarasa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("school_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.IosShare,
                                contentDescription = "Shiriki Ratiba ya Shule",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = onRegenerate,
                            enabled = !state.isGenerating,
                            modifier = Modifier.testTag("school_regenerate_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (state.isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Panga Upya", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // iOS-style Segmented Control for School Sub-Tabs
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SchoolSubTab.entries.forEach { tab ->
                            val selected = state.subTab == tab
                            Surface(
                                onClick = { onSubTabSelect(tab) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("school_subtab_${tab.name}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.titleSw,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (state.subTab) {
            SchoolSubTab.GRID -> SchoolGridTabContent(
                state = state,
                onViewModeSelect = onViewModeSelect,
                onClassSelect = onClassSelect,
                onTeacherSelect = onTeacherSelect,
                onRoomSelect = onRoomSelect,
                onCardClick = onCardClick,
                onMoveTargetClick = onMoveTargetClick,
                onCancelMove = onCancelMove,
                validateMove = validateMove
            )
            SchoolSubTab.LESSONS -> lessonsContent()
            SchoolSubTab.TEACHERS -> teachersContent()
            SchoolSubTab.SETTINGS -> settingsContent()
        }
    }
}

@Composable
private fun SchoolGridTabContent(
    state: SchoolTimetableUiState,
    onViewModeSelect: (SchoolGridViewMode) -> Unit,
    onClassSelect: (String) -> Unit,
    onTeacherSelect: (String) -> Unit,
    onRoomSelect: (String) -> Unit,
    onCardClick: (PlacedLessonCard) -> Unit,
    onMoveTargetClick: (Int, Int) -> Unit,
    onCancelMove: () -> Unit,
    validateMove: (PlacedLessonCard, Int, Int) -> SwapValidationResult
) {
    val timetable = state.timetable
    if (timetable == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Move / Swap Banner (when moving a card)
        item {
            AnimatedVisibility(visible = state.movingCard != null) {
                state.movingCard?.let { card ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(card.colorArgb).copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, Color(card.colorArgb)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hali ya Kuhamisha: ${card.subjectName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(card.colorArgb)
                                )
                                Text(
                                    text = "Gusa nafasi ya kijani ili kuhamisha au kubadilisha kipindi. Nyekundu inaonyesha mgongano.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = onCancelMove) {
                                Text("Ghairi")
                            }
                        }
                    }
                }
            }
        }

        // Unplaced warning if any
        if (timetable.unplaced.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Vipindi ${timetable.unplaced.size} Vimekosa Nafasi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        timetable.unplaced.take(3).forEach { u ->
                            Text(
                                text = "• ${u.className} — ${u.subjectName} (${u.teacherName}): ${u.reasonSw}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // View Mode Switcher (Darasa / Mwalimu / Chumba / Zote)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SchoolGridViewMode.entries.forEach { mode ->
                    val selected = state.viewMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onViewModeSelect(mode) },
                        label = { Text(mode.labelSw, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("school_viewmode_${mode.name}")
                    )
                }
            }
        }

        // Entity Selector Pills (Class / Teacher / Room)
        if (state.viewMode != SchoolGridViewMode.MASTER) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (state.viewMode) {
                        SchoolGridViewMode.BY_CLASS -> {
                            items(state.input.classes, key = { it.id }) { cls ->
                                val selected = state.selectedClassId == cls.id
                                EntityPill(
                                    label = cls.name,
                                    selected = selected,
                                    onClick = { onClassSelect(cls.id) }
                                )
                            }
                        }
                        SchoolGridViewMode.BY_TEACHER -> {
                            items(state.input.teachers, key = { it.id }) { tch ->
                                val selected = state.selectedTeacherId == tch.id
                                EntityPill(
                                    label = tch.name,
                                    selected = selected,
                                    onClick = { onTeacherSelect(tch.id) }
                                )
                            }
                        }
                        SchoolGridViewMode.BY_ROOM -> {
                            items(state.input.rooms, key = { it.id }) { rm ->
                                val selected = state.selectedRoomId == rm.id
                                EntityPill(
                                    label = rm.name,
                                    selected = selected,
                                    onClick = { onRoomSelect(rm.id) }
                                )
                            }
                        }
                        SchoolGridViewMode.MASTER -> Unit
                    }
                }
            }
        }

        // Main Colorful Timetable Matrix Card (iPhone/iPad Inset Grouped Style)
        if (state.viewMode == SchoolGridViewMode.MASTER) {
            items(state.input.classes, key = { it.id }) { cls ->
                val classCards = timetable.cards.filter { it.classId == cls.id }
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cls.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${classCards.size} vipindi/wiki",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        WeeklyColorfulGrid(
                            bell = timetable.bell,
                            cards = classCards,
                            viewMode = SchoolGridViewMode.BY_CLASS,
                            movingCard = null,
                            validateMove = validateMove,
                            onCardClick = onCardClick,
                            onMoveTargetClick = onMoveTargetClick
                        )
                    }
                }
            }
        } else {
            val filteredCards = when (state.viewMode) {
                SchoolGridViewMode.BY_CLASS -> timetable.cards.filter { it.classId == state.selectedClassId }
                SchoolGridViewMode.BY_TEACHER -> timetable.cards.filter { it.teacherId == state.selectedTeacherId }
                SchoolGridViewMode.BY_ROOM -> timetable.cards.filter { it.roomId == state.selectedRoomId }
                SchoolGridViewMode.MASTER -> timetable.cards
            }

            item {
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        WeeklyColorfulGrid(
                            bell = timetable.bell,
                            cards = filteredCards,
                            viewMode = state.viewMode,
                            movingCard = state.movingCard,
                            validateMove = validateMove,
                            onCardClick = onCardClick,
                            onMoveTargetClick = onMoveTargetClick
                        )
                    }
                }
            }

            // Color Legend (Masomo & Rangi Zake)
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Mwongozo wa Rangi za Masomo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.input.subjects.forEach { subj ->
                                val c = Color(subj.colorArgb)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = c.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, c.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                        )
                                        Text(
                                            text = "${subj.shortCode} • ${subj.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun WeeklyColorfulGrid(
    bell: SchoolBellConfig,
    cards: List<PlacedLessonCard>,
    viewMode: SchoolGridViewMode,
    movingCard: PlacedLessonCard?,
    validateMove: (PlacedLessonCard, Int, Int) -> SwapValidationResult,
    onCardClick: (PlacedLessonCard) -> Unit,
    onMoveTargetClick: (Int, Int) -> Unit
) {
    val days = bell.activeDays()
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(horizontalScroll),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header Row (Time + Days)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(66.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "KIPINDI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            days.forEach { day ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.width(96.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = day.shortSw,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = day.fullSw,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Period Rows + Break Dividers
        for (p in 0 until bell.periodsPerDay) {
            val (start, end) = bell.periodTimeRange(p)

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sticky-style Period Time Cell
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .width(66.dp)
                        .height(68.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "P${p + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = start,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            fontSize = 10.sp
                        )
                        Text(
                            text = end,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Day Cells
                days.forEach { day ->
                    val cellCard = cards.firstOrNull { it.dayIndex == day.index && it.periodIndex == p }
                    val moveCheck = movingCard?.let { validateMove(it, day.index, p) }

                    GridPeriodCell(
                        card = cellCard,
                        viewMode = viewMode,
                        isMovingSource = movingCard != null && movingCard.id == cellCard?.id,
                        moveCheck = moveCheck,
                        onClick = {
                            if (movingCard != null) {
                                onMoveTargetClick(day.index, p)
                            } else if (cellCard != null) {
                                onCardClick(cellCard)
                            }
                        }
                    )
                }
            }

            // Short Break Banner
            if (p + 1 == bell.shortBreakAfterPeriod) {
                bell.shortBreakTimeRange()?.let { range ->
                    BreakDividerRow(
                        label = "MAPUMZIKO MAFUPI (SHORT BREAK) • $range",
                        totalWidth = (66 + (days.size * 102)).dp
                    )
                }
            }

            // Lunch Break Banner
            if (p + 1 == bell.lunchBreakAfterPeriod) {
                bell.lunchBreakTimeRange()?.let { range ->
                    BreakDividerRow(
                        label = "CHAKULA CHA MCHANA (LUNCH BREAK) • $range",
                        totalWidth = (66 + (days.size * 102)).dp
                    )
                }
            }
        }
    }
}

@Composable
private fun GridPeriodCell(
    card: PlacedLessonCard?,
    viewMode: SchoolGridViewMode,
    isMovingSource: Boolean,
    moveCheck: SwapValidationResult?,
    onClick: () -> Unit
) {
    val borderColor = when {
        isMovingSource -> MaterialTheme.colorScheme.primary
        moveCheck != null && moveCheck.isSafe -> Color(0xFF16A34A)
        moveCheck != null && !moveCheck.isSafe -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
        card != null -> Color(card.colorArgb).copy(alpha = 0.48f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val borderWidth = if (moveCheck != null || isMovingSource) 2.dp else 1.dp

    if (card == null) {
        Surface(
            modifier = Modifier
                .width(96.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = moveCheck != null, onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = when {
                moveCheck?.isSafe == true -> Color(0xFF16A34A).copy(alpha = 0.12f)
                moveCheck?.isSafe == false -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            },
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        moveCheck?.isSafe == true -> "Weka Hapa"
                        moveCheck?.isSafe == false -> "Mgongano"
                        else -> "—"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        moveCheck?.isSafe == true -> Color(0xFF15803D)
                        moveCheck?.isSafe == false -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    },
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        val subjColor = Color(card.colorArgb)
        Surface(
            onClick = onClick,
            modifier = Modifier
                .width(96.dp)
                .height(68.dp)
                .testTag("school_cell_${card.dayIndex}_${card.periodIndex}"),
            shape = RoundedCornerShape(12.dp),
            color = subjColor.copy(alpha = 0.14f),
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Vivid Left Color Bar (iOS Calendar / aSc style)
                Box(
                    modifier = Modifier
                        .width(4.5.dp)
                        .fillMaxHeight()
                        .background(subjColor)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = card.subjectShort,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = subjColor,
                            maxLines = 1
                        )
                        if (card.isDoublePeriod) {
                            Surface(
                                color = subjColor,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "2×",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = when (viewMode) {
                            SchoolGridViewMode.BY_CLASS -> card.teacherInitials
                            SchoolGridViewMode.BY_TEACHER -> card.className
                            SchoolGridViewMode.BY_ROOM -> "${card.className} • ${card.teacherInitials}"
                            SchoolGridViewMode.MASTER -> card.teacherInitials
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = card.roomName.replace("Darasa ", "").replace("Maabara ", "Lab "),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakDividerRow(label: String, totalWidth: androidx.compose.ui.unit.Dp) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier
            .width(totalWidth)
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp)
        )
    }
}

@Composable
private fun EntityPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}
