package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.SchoolTimetableUiState
import com.example.ui.theme.JetBrainsMono

@Composable
fun SchoolLessonsTab(
    state: SchoolTimetableUiState,
    onSubjectColorChange: (String, Long) -> Unit,
    onAddOrUpdateLesson: (String?, String, String, String, Int, Int) -> Unit,
    onDeleteLesson: (String) -> Unit
) {
    var filterClassId by remember { mutableStateOf(state.selectedClassId) }
    var editingLesson by remember { mutableStateOf<SchoolLessonSpec?>(null) }
    var showLessonDialog by remember { mutableStateOf(false) }

    val subjectMap = remember(state.input.subjects) { state.input.subjects.associateBy { it.id } }
    val teacherMap = remember(state.input.teachers) { state.input.teachers.associateBy { it.id } }
    val classMap = remember(state.input.classes) { state.input.classes.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subject Color Customizer
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Rangi za Masomo (Gusa kubadilisha rangi)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    state.input.subjects.forEach { subj ->
                        val activeColor = Color(subj.colorArgb)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(activeColor)
                                )
                                Text(
                                    text = "${subj.shortCode} • ${subj.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SubjectColorPalette.curatedColors.take(8).forEach { hex ->
                                    val isChosen = subj.colorArgb == hex
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .then(
                                                if (isChosen) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { onSubjectColorChange(subj.id, hex) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lessons Header + Class Filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kadi za Masomo (aSc Cards)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(
                    onClick = {
                        editingLesson = null
                        showLessonDialog = true
                    },
                    modifier = Modifier.testTag("add_school_lesson_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ongeza Somo")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.input.classes, key = { it.id }) { cls ->
                    FilterChip(
                        selected = filterClassId == cls.id,
                        onClick = { filterClassId = cls.id },
                        label = { Text(cls.name) }
                    )
                }
            }
        }

        val filteredLessons = state.input.lessons.filter { it.classId == filterClassId }
        items(filteredLessons, key = { it.id }) { lesson ->
            val subj = subjectMap[lesson.subjectId]
            val tch = teacherMap[lesson.teacherId]
            val cls = classMap[lesson.classId]
            val color = Color(subj?.colorArgb ?: 0xFF2563EB)

            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${subj?.name ?: lesson.subjectId} (${cls?.name ?: ""})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tch?.name ?: ""} • Vipindi ${lesson.periodsPerWeek}/wiki" +
                                if (lesson.doublePeriodsCount > 0) " • ${lesson.doublePeriodsCount}× Double" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        editingLesson = lesson
                        showLessonDialog = true
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Hariri kipindi")
                    }
                    IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Futa kipindi")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showLessonDialog) {
        AddEditLessonDialog(
            existing = editingLesson,
            defaultClassId = filterClassId,
            classes = state.input.classes,
            subjects = state.input.subjects,
            teachers = state.input.teachers,
            onDismiss = { showLessonDialog = false },
            onConfirm = { clsId, subId, tchId, perWeek, doubles ->
                onAddOrUpdateLesson(editingLesson?.id, clsId, subId, tchId, perWeek, doubles)
                showLessonDialog = false
            }
        )
    }
}

@Composable
fun SchoolTeachersTimeOffTab(
    state: SchoolTimetableUiState,
    onSelectTeacher: (String) -> Unit,
    onToggleSlot: (String, Int, Int) -> Unit,
    onToggleDay: (String, Int) -> Unit,
    onUpdateMaxPerDay: (String, Int) -> Unit,
    onAddTeacher: (String, Int) -> Unit
) {
    var showAddTeacherDialog by remember { mutableStateOf(false) }
    val selectedTeacher = state.input.teachers.firstOrNull { it.id == state.timeOffTeacherId }
        ?: state.input.teachers.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Muda wa Mwalimu (aSc Time-Off)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gusa kisanduku kuweka Hayupo (Nyekundu) au Yupo (Kijani).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = { showAddTeacherDialog = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mwalimu")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.input.teachers, key = { it.id }) { tch ->
                    FilterChip(
                        selected = selectedTeacher?.id == tch.id,
                        onClick = { onSelectTeacher(tch.id) },
                        label = { Text(tch.name) }
                    )
                }
            }
        }

        if (selectedTeacher != null) {
            item {
                ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(selectedTeacher.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Kiwango cha juu kwa siku: vipindi ${selectedTeacher.maxPeriodsPerDay}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    onUpdateMaxPerDay(selectedTeacher.id, selectedTeacher.maxPeriodsPerDay - 1)
                                }) {
                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Punguza")
                                }
                                Text(
                                    text = "${selectedTeacher.maxPeriodsPerDay}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = {
                                    onUpdateMaxPerDay(selectedTeacher.id, selectedTeacher.maxPeriodsPerDay + 1)
                                }) {
                                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Ongeza")
                                }
                            }
                        }

                        // Time-off Matrix
                        val days = state.input.bell.activeDays()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.width(48.dp))
                                days.forEach { day ->
                                    Surface(
                                        onClick = { onToggleDay(selectedTeacher.id, day.index) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.width(56.dp).height(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = day.shortSw,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            for (p in 0 until state.input.bell.periodsPerDay) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "P${p + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    days.forEach { day ->
                                        val isOff = "${day.index}_$p" in selectedTeacher.unavailableSlots
                                        val bg = if (isOff) Color(0xFFDC2626).copy(alpha = 0.16f) else Color(0xFF16A34A).copy(alpha = 0.15f)
                                        val fg = if (isOff) Color(0xFFDC2626) else Color(0xFF15803D)
                                        Surface(
                                            onClick = { onToggleSlot(selectedTeacher.id, day.index, p) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = bg,
                                            border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .width(56.dp)
                                                .height(40.dp)
                                                .testTag("timeoff_${day.index}_$p")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isOff) Icons.Filled.Close else Icons.Filled.Check,
                                                    contentDescription = if (isOff) "Hayupo" else "Yupo",
                                                    tint = fg,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                                Text("Yupo (Available)", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                Text("Hayupo (Time-Off)", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showAddTeacherDialog) {
        var name by remember { mutableStateOf("") }
        var maxDay by remember { mutableStateOf("6") }
        AlertDialog(
            onDismissRequest = { showAddTeacherDialog = false },
            title = { Text("Ongeza Mwalimu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Jina la Mwalimu") },
                        placeholder = { Text("Mfano: Mwl. Baraka Joel") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = maxDay,
                        onValueChange = { maxDay = it.filter { c -> c.isDigit() } },
                        label = { Text("Vipindi vya Juu kwa Siku") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddTeacher(name, maxDay.toIntOrNull() ?: 6)
                        showAddTeacherDialog = false
                    }
                }) { Text("Hifadhi") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTeacherDialog = false }) { Text("Ghairi") }
            }
        )
    }
}

@Composable
fun SchoolBellSettingsTab(
    state: SchoolTimetableUiState,
    onUpdateBell: ((SchoolBellConfig) -> SchoolBellConfig) -> Unit,
    onUpdateConstraints: ((SchoolConstraintsConfig) -> SchoolConstraintsConfig) -> Unit,
    onAddClass: (String) -> Unit,
    onResetDefault: () -> Unit
) {
    var showAddClassDialog by remember { mutableStateOf(false) }
    val bell = state.input.bell
    val constraints = state.input.constraints

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Mpangilio wa Kengele (Bell Times)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vipindi kwa Siku", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(7, 8, 9, 10).forEach { count ->
                                FilterChip(
                                    selected = bell.periodsPerDay == count,
                                    onClick = { onUpdateBell { it.copy(periodsPerDay = count) } },
                                    label = { Text("$count") }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Urefu wa Kipindi", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(35, 40, 45).forEach { mins ->
                                FilterChip(
                                    selected = bell.periodDurationMinutes == mins,
                                    onClick = { onUpdateBell { it.copy(periodDurationMinutes = mins) } },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Siku za Wiki", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = bell.daysCount == 5,
                                onClick = { onUpdateBell { it.copy(daysCount = 5) } },
                                label = { Text("Jumatatu – Ijumaa") }
                            )
                            FilterChip(
                                selected = bell.daysCount == 6,
                                onClick = { onUpdateBell { it.copy(daysCount = 6) } },
                                label = { Text("+ Jumamosi") }
                            )
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kanuni za aSc TimeTables", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    ConstraintToggleRow(
                        title = "Zuia somo kurudiwa mara mbili kwa siku",
                        checked = constraints.avoidSameSubjectTwicePerDay,
                        onChange = { v -> onUpdateConstraints { it.copy(avoidSameSubjectTwicePerDay = v) } }
                    )
                    ConstraintToggleRow(
                        title = "Sambaza masomo sawasawa kwa wiki",
                        checked = constraints.distributeEvenlyAcrossWeek,
                        onChange = { v -> onUpdateConstraints { it.copy(distributeEvenlyAcrossWeek = v) } }
                    )
                    ConstraintToggleRow(
                        title = "Masomo mazito (Hisabati/Sayansi) asubuhi",
                        checked = constraints.heavySubjectsInMorning,
                        onChange = { v -> onUpdateConstraints { it.copy(heavySubjectsInMorning = v) } }
                    )
                    ConstraintToggleRow(
                        title = "Heshimu Time-Off ya Walimu",
                        checked = constraints.respectTeacherTimeOff,
                        onChange = { v -> onUpdateConstraints { it.copy(respectTeacherTimeOff = v) } }
                    )
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Madarasa (${state.input.classes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalButton(onClick = { showAddClassDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ongeza Darasa")
                        }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.input.classes.forEach { cls ->
                            AssistChip(onClick = {}, label = { Text(cls.name) })
                        }
                    }
                    OutlinedButton(onClick = onResetDefault, modifier = Modifier.fillMaxWidth()) {
                        Text("Rejesha Mpangilio wa Awali wa Shule")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showAddClassDialog) {
        var className by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddClassDialog = false },
            title = { Text("Ongeza Darasa Jipya") },
            text = {
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Jina la Darasa") },
                    placeholder = { Text("Mfano: Form 1B au Form 5 EGM") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (className.isNotBlank()) {
                        onAddClass(className)
                        showAddClassDialog = false
                    }
                }) { Text("Hifadhi") }
            },
            dismissButton = {
                TextButton(onClick = { showAddClassDialog = false }) { Text("Ghairi") }
            }
        )
    }
}

@Composable
private fun ConstraintToggleRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AddEditLessonDialog(
    existing: SchoolLessonSpec?,
    defaultClassId: String,
    classes: List<SchoolClassDef>,
    subjects: List<SchoolSubjectDef>,
    teachers: List<SchoolTeacherDef>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, Int) -> Unit
) {
    var classId by remember { mutableStateOf(existing?.classId ?: defaultClassId) }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()) }
    var teacherId by remember { mutableStateOf(existing?.teacherId ?: teachers.firstOrNull()?.id.orEmpty()) }
    var periodsPerWeek by remember { mutableStateOf(existing?.periodsPerWeek ?: 4) }
    var doublePeriods by remember { mutableStateOf(existing?.doublePeriodsCount ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Ongeza Kipindi cha Somo" else "Hariri Kipindi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Darasa:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classes.forEach { cls ->
                        FilterChip(selected = classId == cls.id, onClick = { classId = cls.id }, label = { Text(cls.name) })
                    }
                }
                Text("Somo:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { sub ->
                        FilterChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, label = { Text(sub.shortCode) })
                    }
                }
                Text("Mwalimu:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    teachers.forEach { tch ->
                        FilterChip(selected = teacherId == tch.id, onClick = { teacherId = tch.id }, label = { Text(tch.initials) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vipindi/Wiki: $periodsPerWeek", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        IconButton(onClick = { if (periodsPerWeek > 1) periodsPerWeek-- }) {
                            Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Punguza")
                        }
                        IconButton(onClick = { if (periodsPerWeek < 12) periodsPerWeek++ }) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Ongeza")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Double Periods: $doublePeriods", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        IconButton(onClick = { if (doublePeriods > 0) doublePeriods-- }) {
                            Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Punguza")
                        }
                        IconButton(onClick = { if (doublePeriods < periodsPerWeek / 2) doublePeriods++ }) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Ongeza")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(classId, subjectId, teacherId, periodsPerWeek, doublePeriods) }) {
                Text("Hifadhi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ghairi") }
        }
    )
}
