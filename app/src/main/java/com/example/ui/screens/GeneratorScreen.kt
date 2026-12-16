package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.*
import com.example.ui.SchedulerUiState
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratorScreen(
    state: SchedulerUiState,
    onTitleChange: (String) -> Unit,
    onScopeChange: (ExamScope) -> Unit,
    onOLevelTypeChange: (OLevelExamType) -> Unit,
    onStartDateChange: (ExamDate) -> Unit,
    onEndDateChange: (ExamDate) -> Unit,
    onCompressedModeToggle: (Boolean) -> Unit,
    onSkipHolidaysToggle: (Boolean) -> Unit,
    onOLevelPracticalsToggle: (Boolean) -> Unit,
    onOLevelCandidatesChange: (Int) -> Unit,
    onApplyPreset: () -> Unit,
    onGenerateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var candidateText by remember(state.input.oLevelCoreCandidates) {
        mutableStateOf(state.input.oLevelCoreCandidates.toString())
    }

    val scrollState = rememberScrollState()
    val input = state.input
    val workingDays = state.previewWorkingDaysCount
    val totalSlots = workingDays * 2
    val skippedDays = state.previewSkippedDaysCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_scheduler),
                    contentDescription = "Muonekano wa ratiba ya mitihani",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.28f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "NECTA ENGINE • O & A LEVEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        FilledTonalButton(
                            onClick = onApplyPreset,
                            modifier = Modifier.testTag("apply_preset_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Mfano 10–21 Ago", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Column {
                        Text(
                            text = "Zalisha Ratiba Kiotomatiki",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ingiza tarehe ya mwanzo na mwisho kupata ratiba isiyo na mgongano wa tahasusi, practicals, vyumba na wasimamizi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Section 1: Exam Identity & Level Scope
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    icon = Icons.Outlined.School,
                    title = "1. Ngazi na Taarifa za Mtihani"
                )

                OutlinedTextField(
                    value = input.title,
                    onValueChange = onTitleChange,
                    label = { Text("Jina la Ratiba / Muhula") },
                    placeholder = { Text("Mfano: Mtihani wa Mock Agosti 2026") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_title_input"),
                    leadingIcon = {
                        Icon(Icons.Outlined.EditCalendar, contentDescription = null)
                    }
                )

                Text(
                    text = "Chagua Ngazi (O-Level / A-Level)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExamScope.entries.forEachIndexed { index, scope ->
                        SegmentedButton(
                            selected = input.examScope == scope,
                            onClick = { onScopeChange(scope) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ExamScope.entries.size),
                            modifier = Modifier.testTag("scope_${scope.name}")
                        ) {
                            Text(
                                text = scope.labelSw,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (input.examScope != ExamScope.A_LEVEL_ONLY) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Muundo wa O-Level (Muda wa Karatasi)",
                        style = MaterialTheme.typography.labelLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OLevelExamType.entries.forEach { type ->
                            val selected = input.oLevelType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onOLevelTypeChange(type) },
                                label = {
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(type.labelSw, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (type == OLevelExamType.CSEE) "Saa 2.5 – 3 + Practicals" else "Saa 2 – 2.5",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("olevel_type_${type.code}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = candidateText,
                            onValueChange = { raw ->
                                candidateText = raw.filter { it.isDigit() }
                                candidateText.toIntOrNull()?.let { onOLevelCandidatesChange(it) }
                            },
                            label = { Text("Watahiniwa (Core O-Level)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("olevel_candidates_input")
                        )

                        if (input.oLevelType == OLevelExamType.CSEE) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onOLevelPracticalsToggle(!input.includeOLevelSciencePracticals) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Practicals (2A)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Bio/Phy/Chem", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = input.includeOLevelSciencePracticals,
                                        onCheckedChange = onOLevelPracticalsToggle
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Date Window (IN: Tarehe ya Mwanzo & Mwisho)
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = "2. Tarehe za Mtihani (Jumatatu – Ijumaa)"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateSelectTile(
                        label = "Tarehe ya Mwanzo",
                        date = input.startDate,
                        onClick = { showStartDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_date_button")
                    )
                    DateSelectTile(
                        label = "Tarehe ya Mwisho",
                        date = input.endDate,
                        onClick = { showEndDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("end_date_button")
                    )
                }

                // Live Working-Day Slot Calculator Pill
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (workingDays > 0) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (workingDays > 0) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.error
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (workingDays > 0) Icons.Outlined.EventAvailable else Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = if (workingDays > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Siku $workingDays za kazi = Vipindi (Slots) $totalSlots",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Asubuhi (08:00) & Mchana (14:00) • Siku $skippedDays (wikendi/sikukuu) zimerukwa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section 3: NECTA Rules & Compressed Mode
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    icon = Icons.Outlined.Tune,
                    title = "3. Kanuni za NECTA na Mpangilio"
                )

                RuleSwitchRow(
                    title = "Compressed Mode (Muda Mfupi)",
                    subtitle = "Ruhusu karatasi 2 za somo moja siku moja (Asubuhi & Mchana) ikiwa dirisha la tarehe ni fupi.",
                    checked = input.compressedMode,
                    onCheckedChange = onCompressedModeToggle,
                    testTag = "compressed_mode_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                RuleSwitchRow(
                    title = "Ruka Sikukuu za Kitaifa (Tanzania)",
                    subtitle = "Huzuia mtihani kupangwa kwenye sikukuu za umma (${TanzaniaHolidays.fixedHolidays.size} za kudumu + ${input.customHolidays.size} maalum).",
                    checked = input.skipHolidays,
                    onCheckedChange = onSkipHolidaysToggle,
                    testTag = "skip_holidays_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Active Resources Snapshot
                val activeCombos = input.combinations.count { it.enabled && it.candidateCount > 0 }
                val activeElectives = input.oLevelElectives.count { it.enabled }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip(
                        label = "$activeCombos Tahasusi",
                        icon = Icons.Outlined.AccountTree,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryChip(
                        label = "$activeElectives Electives",
                        icon = Icons.Outlined.MenuBook,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryChip(
                        label = "${input.rooms.size} Vyumba",
                        icon = Icons.Outlined.MeetingRoom,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Generate CTA
        Button(
            onClick = onGenerateClick,
            enabled = !state.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .height(56.dp)
                .testTag("generate_timetable_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(12.dp))
                Text("Inazalisha Ratiba...", style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Zalisha Ratiba ya NECTA Sasa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showStartDatePicker) {
        NectaDatePickerDialog(
            initialDate = input.startDate,
            title = "Chagua Tarehe ya Mwanzo",
            onDismiss = { showStartDatePicker = false },
            onConfirm = { picked ->
                onStartDateChange(picked)
                showStartDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        NectaDatePickerDialog(
            initialDate = input.endDate,
            title = "Chagua Tarehe ya Mwisho",
            onDismiss = { showEndDatePicker = false },
            onConfirm = { picked ->
                onEndDateChange(picked)
                showEndDatePicker = false
            }
        )
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DateSelectTile(
    label: String,
    date: ExamDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = date.formatShortWithYear(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = date.dayNameSwahili(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SummaryChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NectaDatePickerDialog(
    initialDate: ExamDate,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (ExamDate) -> Unit
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toUtcMidnightMillis()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onConfirm(ExamDate.fromUtcMillis(millis))
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("Chagua")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Ghairi")
            }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}
