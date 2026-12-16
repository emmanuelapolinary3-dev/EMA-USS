package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.SchedulerUiState
import com.example.ui.theme.JetBrainsMono

private enum class ResourceSection(val titleSw: String) {
    SUBJECTS("Tahasusi & Masomo"),
    ROOMS("Vyumba & Maabara"),
    INVIGILATORS("Wasimamizi"),
    HOLIDAYS("Sikukuu")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourcesScreen(
    state: SchedulerUiState,
    onToggleCombination: (String, Boolean) -> Unit,
    onCombinationCandidatesChange: (String, Int) -> Unit,
    onToggleElective: (String, Boolean) -> Unit,
    onElectiveCandidatesChange: (String, Int) -> Unit,
    onAddRoom: (String, Int, Boolean, String?) -> Unit,
    onRemoveRoom: (String) -> Unit,
    onAddInvigilator: (String, String, Set<String>) -> Unit,
    onRemoveInvigilator: (String) -> Unit,
    onAddCustomHoliday: (ExamDate) -> Unit,
    onRemoveCustomHoliday: (ExamDate) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(ResourceSection.SUBJECTS) }
    var showAddRoomDialog by remember { mutableStateOf(false) }
    var showAddInvigilatorDialog by remember { mutableStateOf(false) }
    var showAddHolidayPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(
            selectedTabIndex = activeSection.ordinal,
            edgePadding = 12.dp
        ) {
            ResourceSection.entries.forEach { section ->
                Tab(
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    text = {
                        Text(
                            text = section.titleSw,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("resource_tab_${section.name}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSection) {
                ResourceSection.SUBJECTS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tahasusi za A-Level (ACSEE)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onResetDefaults) {
                                Text("Rejesha Awali")
                            }
                        }
                    }

                    items(state.input.combinations, key = { it.code }) { combo ->
                        CombinationCard(
                            combo = combo,
                            onToggle = { enabled -> onToggleCombination(combo.code, enabled) },
                            onCandidateChange = { count -> onCombinationCandidatesChange(combo.code, count) }
                        )
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Masomo ya Uchaguzi O-Level (Electives)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(state.input.oLevelElectives, key = { it.subjectKey }) { elec ->
                        ElectiveCard(
                            elective = elec,
                            onToggle = { enabled -> onToggleElective(elec.subjectKey, enabled) },
                            onCandidateChange = { count -> onElectiveCandidatesChange(elec.subjectKey, count) }
                        )
                    }
                }

                ResourceSection.ROOMS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kumbi, Madarasa & Maabara",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hutumiwa kugawa watahiniwa (Idadi ÷ Uwezo) na mikondo ya practicals.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAddRoomDialog = true },
                                modifier = Modifier.testTag("add_room_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ongeza")
                            }
                        }
                    }

                    items(state.input.rooms, key = { it.id }) { room ->
                        RoomCard(room = room, onDelete = { onRemoveRoom(room.id) })
                    }
                }

                ResourceSection.INVIGILATORS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Orodha ya Wasimamizi",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mfumo huhakikisha mwalimu hasimamii somo analofundisha.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAddInvigilatorDialog = true },
                                modifier = Modifier.testTag("add_invigilator_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ongeza")
                            }
                        }
                    }

                    items(state.input.invigilators, key = { it.id }) { inv ->
                        InvigilatorCard(invigilator = inv, onDelete = { onRemoveInvigilator(inv.id) })
                    }
                }

                ResourceSection.HOLIDAYS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sikukuu Maalum (Eid, Pasaka, n.k.)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ongeza tarehe za sikukuu zinazobadilika au mapumziko ya shule.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAddHolidayPicker = true },
                                modifier = Modifier.testTag("add_holiday_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tarehe")
                            }
                        }
                    }

                    if (state.input.customHolidays.isNotEmpty()) {
                        items(state.input.customHolidays.sorted()) { holidayDate ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = holidayDate.formatSwahiliFull(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(onClick = { onRemoveCustomHoliday(holidayDate) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Ondoa sikukuu")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Sikukuu za Kitaifa za Kudumu (Tanzania)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(TanzaniaHolidays.fixedHolidays) { hol ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(hol.nameSw, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "%02d/%02d".format(hol.dayOfMonth, hol.month),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddRoomDialog) {
        AddRoomDialog(
            onDismiss = { showAddRoomDialog = false },
            onConfirm = { name, cap, isLab, labType ->
                onAddRoom(name, cap, isLab, labType)
                showAddRoomDialog = false
            }
        )
    }

    if (showAddInvigilatorDialog) {
        AddInvigilatorDialog(
            onDismiss = { showAddInvigilatorDialog = false },
            onConfirm = { name, dept, subjects ->
                onAddInvigilator(name, dept, subjects)
                showAddInvigilatorDialog = false
            }
        )
    }

    if (showAddHolidayPicker) {
        NectaDatePickerDialog(
            initialDate = state.input.startDate,
            title = "Ongeza Tarehe ya Sikukuu",
            onDismiss = { showAddHolidayPicker = false },
            onConfirm = { picked ->
                onAddCustomHoliday(picked)
                showAddHolidayPicker = false
            }
        )
    }
}

@Composable
private fun CombinationCard(
    combo: CombinationDefinition,
    onToggle: (Boolean) -> Unit,
    onCandidateChange: (Int) -> Unit
) {
    var countText by remember(combo.code, combo.candidateCount) {
        mutableStateOf(combo.candidateCount.toString())
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(checked = combo.enabled, onCheckedChange = onToggle)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = combo.code,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = combo.nameSw,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedTextField(
                value = countText,
                onValueChange = { raw ->
                    countText = raw.filter { it.isDigit() }
                    countText.toIntOrNull()?.let(onCandidateChange)
                },
                label = { Text("Wanafunzi") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(104.dp)
            )
        }
    }
}

@Composable
private fun ElectiveCard(
    elective: OLevelElectiveConfig,
    onToggle: (Boolean) -> Unit,
    onCandidateChange: (Int) -> Unit
) {
    var countText by remember(elective.subjectKey, elective.candidateCount) {
        mutableStateOf(elective.candidateCount.toString())
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(checked = elective.enabled, onCheckedChange = onToggle)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${elective.subjectName} (${elective.subjectCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Mkondo: ${elective.studentStreams.joinToString()}${if (elective.hasPracticalInCsee) " • Ina Practical" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = countText,
                onValueChange = { raw ->
                    countText = raw.filter { it.isDigit() }
                    countText.toIntOrNull()?.let(onCandidateChange)
                },
                label = { Text("Watahiniwa") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(104.dp)
            )
        }
    }
}

@Composable
private fun RoomCard(room: ExamRoom, onDelete: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (room.isLab) Icons.Outlined.Science else Icons.Outlined.MeetingRoom,
                contentDescription = null,
                tint = if (room.isLab) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(room.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = if (room.isLab) "Maabara (${room.labType}) • Meza ${room.capacity}" else "Ukumbi/Darasa • Uwezo ${room.capacity}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Futa chumba")
            }
        }
    }
}

@Composable
private fun InvigilatorCard(invigilator: Invigilator, onDelete: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Badge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(invigilator.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Idara: ${invigilator.department} • Hafundishi/Hatumwi kwenye masomo yake (${invigilator.taughtSubjectKeys.size})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Futa msimamizi")
            }
        }
    }
}

@Composable
private fun AddRoomDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Boolean, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("40") }
    var isLab by remember { mutableStateOf(false) }
    var labType by remember { mutableStateOf("PHYSICS") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ongeza Chumba / Maabara") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Jina la Chumba") },
                    placeholder = { Text("Mfano: Darasa la 3C") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter { c -> c.isDigit() } },
                    label = { Text("Uwezo (Idadi ya Viti/Meza)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isLab, onCheckedChange = { isLab = it })
                    Text("Hii ni Maabara ya Practicals")
                }
                if (isLab) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PHYSICS", "CHEMISTRY", "BIOLOGY", "COMPUTER").forEach { type ->
                            FilterChip(
                                selected = labType == type,
                                onClick = { labType = type },
                                label = { Text(type.take(4)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cap = capacity.toIntOrNull() ?: 40
                    if (name.isNotBlank()) onConfirm(name, cap, isLab, labType)
                }
            ) {
                Text("Hifadhi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ghairi") }
        }
    )
}

@Composable
private fun AddInvigilatorDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Set<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    val selectedSubjects = remember { mutableStateListOf<String>() }

    val subjectOptions = listOf(
        "OL_MATH" to "Basic Math",
        "OL_PHYSICS" to "O-Phy",
        "AL_PHYSICS" to "A-Phy",
        "OL_CHEMISTRY" to "O-Chem",
        "AL_CHEMISTRY" to "A-Chem",
        "OL_BIOLOGY" to "O-Bio",
        "AL_BIOLOGY" to "A-Bio",
        "OL_ENGLISH" to "O-Eng",
        "OL_KISWAHILI" to "O-Kisw",
        "AL_HISTORY" to "A-Hist",
        "AL_ECONOMICS" to "A-Econ"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ongeza Msimamizi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Jina la Mwalimu") },
                    placeholder = { Text("Mfano: Mwl. Asha Juma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Idara / Somo Kuu") },
                    placeholder = { Text("Mfano: Fizikia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Masomo Anayofundisha (hatawekwa kusimamia):",
                    style = MaterialTheme.typography.labelMedium
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subjectOptions.forEach { (key, label) ->
                        val picked = key in selectedSubjects
                        FilterChip(
                            selected = picked,
                            onClick = {
                                if (picked) selectedSubjects.remove(key) else selectedSubjects.add(key)
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name, department, selectedSubjects.toSet())
                }
            ) {
                Text("Hifadhi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ghairi") }
        }
    )
}
