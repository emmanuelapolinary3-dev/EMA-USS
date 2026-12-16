package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.repository.SchedulerRepository
import com.example.domain.model.GeneratedTimetable
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedEmaUsstShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedEmaUsstShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val firestore = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val repository = remember(firestore) { SchedulerRepository(firestore) }

    LaunchedEffect(user.uid) {
        repository.ensureUserProfile(user)
    }

    val schedulerViewModel: SchedulerViewModel = viewModel(
        key = "scheduler_${user.uid}",
        factory = viewModelFactory {
            initializer {
                SchedulerViewModel(repository = repository, currentUserId = user.uid)
            }
        }
    )

    val schoolViewModel: SchoolTimetableViewModel = viewModel(
        key = "school_${user.uid}",
        factory = viewModelFactory {
            initializer {
                SchoolTimetableViewModel(repository = repository, currentUserId = user.uid)
            }
        }
    )

    EmaUsstApp(
        viewModel = schedulerViewModel,
        schoolViewModel = schoolViewModel,
        userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: "Mtumiaji",
        userEmail = user.email,
        onSignOut = {
            signOut(credentialManager = credentialManager, scope = scope)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmaUsstApp(
    viewModel: SchedulerViewModel,
    schoolViewModel: SchoolTimetableViewModel,
    userDisplayName: String = "Mtumiaji",
    userEmail: String? = null,
    onSignOut: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val schoolState by schoolViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(schoolState.statusMessage) {
        val msg = schoolState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            schoolViewModel.clearStatusMessage()
        }
    }

    val shouldHandleBack = state.selectedExamDetail != null ||
        schoolState.selectedCard != null ||
        schoolState.movingCard != null ||
        (state.activeTab == AppTab.SCHOOL && schoolState.subTab != SchoolSubTab.GRID) ||
        state.activeTab != AppTab.GENERATOR

    BackHandler(enabled = shouldHandleBack) {
        when {
            state.selectedExamDetail != null -> viewModel.openExamDetail(null)
            schoolState.selectedCard != null -> schoolViewModel.openCardDetail(null)
            schoolState.movingCard != null -> schoolViewModel.cancelMoveMode()
            state.activeTab == AppTab.SCHOOL && schoolState.subTab != SchoolSubTab.GRID ->
                schoolViewModel.selectSubTab(SchoolSubTab.GRID)
            state.activeTab != AppTab.GENERATOR -> viewModel.selectTab(AppTab.GENERATOR)
        }
    }

    fun shareTimetable(timetable: GeneratedTimetable) {
        val text = viewModel.exportTimetableText(timetable)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Ratiba ya Mtihani - ${timetable.title}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Shiriki Ratiba ya NECTA"))
    }

    fun shareSchoolTimetable() {
        val text = schoolViewModel.exportVisibleTimetableText()
        if (text.isBlank()) return
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "School Timetables - Ema USST")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Shiriki Ratiba ya Shule"))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "Ema",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Ema USST",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.activeTab == AppTab.SCHOOL) {
                                        "School Timetables • aSc Engine"
                                    } else {
                                        "NECTA & School Timetables"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (state.activeTab != AppTab.TIMETABLE && state.currentTimetable != null) {
                            TextButton(
                                onClick = { viewModel.selectTab(AppTab.TIMETABLE) },
                                modifier = Modifier.testTag("top_view_timetable_action")
                            ) {
                                Text("NECTA")
                            }
                        }
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("account_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = "Akaunti ya Mtumiaji",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.titleSw
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.titleSw,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.titleSw
                                    )
                                },
                                label = { Text(tab.titleSw) },
                                modifier = Modifier.testTag("rail_${tab.name}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.activeTab) {
                        AppTab.GENERATOR -> GeneratorScreen(
                            state = state,
                            onTitleChange = viewModel::updateTitle,
                            onScopeChange = viewModel::updateExamScope,
                            onOLevelTypeChange = viewModel::updateOLevelType,
                            onStartDateChange = viewModel::updateStartDate,
                            onEndDateChange = viewModel::updateEndDate,
                            onCompressedModeToggle = viewModel::toggleCompressedMode,
                            onSkipHolidaysToggle = viewModel::toggleSkipHolidays,
                            onOLevelPracticalsToggle = viewModel::toggleOLevelPracticals,
                            onOLevelCandidatesChange = viewModel::updateOLevelCoreCandidates,
                            onApplyPreset = viewModel::applyAug2026Preset,
                            onGenerateClick = viewModel::generateTimetable
                        )
                        AppTab.TIMETABLE -> TimetableScreen(
                            state = state,
                            onFilterChange = viewModel::setLevelFilter,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onExamClick = viewModel::openExamDetail,
                            onSaveClick = viewModel::saveCurrentTimetable,
                            onShareClick = ::shareTimetable,
                            onGoToGenerator = { viewModel.selectTab(AppTab.GENERATOR) },
                            onQuickGenerate = viewModel::generateTimetable
                        )
                        AppTab.SCHOOL -> SchoolTimetableScreen(
                            state = schoolState,
                            onSubTabSelect = schoolViewModel::selectSubTab,
                            onViewModeSelect = schoolViewModel::selectViewMode,
                            onClassSelect = schoolViewModel::selectClass,
                            onTeacherSelect = schoolViewModel::selectTeacher,
                            onRoomSelect = schoolViewModel::selectRoom,
                            onCardClick = schoolViewModel::openCardDetail,
                            onMoveTargetClick = schoolViewModel::executeMoveOrSwap,
                            onCancelMove = schoolViewModel::cancelMoveMode,
                            validateMove = schoolViewModel::validateMoveTarget,
                            onRegenerate = schoolViewModel::regenerateTimetable,
                            onShare = ::shareSchoolTimetable,
                            lessonsContent = {
                                SchoolLessonsTab(
                                    state = schoolState,
                                    onSubjectColorChange = schoolViewModel::updateSubjectColor,
                                    onAddOrUpdateLesson = schoolViewModel::addOrUpdateLesson,
                                    onDeleteLesson = schoolViewModel::deleteLesson
                                )
                            },
                            teachersContent = {
                                SchoolTeachersTimeOffTab(
                                    state = schoolState,
                                    onSelectTeacher = schoolViewModel::selectTimeOffTeacher,
                                    onToggleSlot = schoolViewModel::toggleTeacherTimeOff,
                                    onToggleDay = schoolViewModel::toggleTeacherDayOff,
                                    onUpdateMaxPerDay = schoolViewModel::updateTeacherMaxPerDay,
                                    onAddTeacher = schoolViewModel::addTeacher
                                )
                            },
                            settingsContent = {
                                SchoolBellSettingsTab(
                                    state = schoolState,
                                    onUpdateBell = schoolViewModel::updateBellConfig,
                                    onUpdateConstraints = schoolViewModel::updateConstraints,
                                    onAddClass = schoolViewModel::addClass,
                                    onResetDefault = schoolViewModel::resetToDefault
                                )
                            }
                        )
                        AppTab.RESOURCES -> ResourcesScreen(
                            state = state,
                            onToggleCombination = viewModel::toggleCombination,
                            onCombinationCandidatesChange = viewModel::updateCombinationCandidates,
                            onToggleElective = viewModel::toggleElective,
                            onElectiveCandidatesChange = viewModel::updateElectiveCandidates,
                            onAddRoom = viewModel::addRoom,
                            onRemoveRoom = viewModel::removeRoom,
                            onAddInvigilator = viewModel::addInvigilator,
                            onRemoveInvigilator = viewModel::removeInvigilator,
                            onAddCustomHoliday = viewModel::addCustomHoliday,
                            onRemoveCustomHoliday = viewModel::removeCustomHoliday,
                            onResetDefaults = viewModel::resetSchoolResourcesToDefault
                        )
                        AppTab.SAVED -> SavedTimetablesScreen(
                            savedTimetables = state.savedTimetables,
                            onOpenTimetable = viewModel::openSavedTimetable,
                            onShareTimetable = ::shareTimetable,
                            onDeleteTimetable = viewModel::deleteSavedTimetable,
                            onGoToGenerator = { viewModel.selectTab(AppTab.GENERATOR) }
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            },
            title = {
                Text(
                    text = userDisplayName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Ratiba na mipangilio yako inasawazishwa kiotomatiki na Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccountDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Toka (Sign out)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Funga")
                }
            }
        )
    }

    state.selectedExamDetail?.let { examItem ->
        ExamDetailSheet(
            item = examItem,
            onDismiss = { viewModel.openExamDetail(null) }
        )
    }

    schoolState.selectedCard?.let { card ->
        SchoolLessonDetailSheet(
            card = card,
            bell = schoolState.input.bell,
            onMoveClick = schoolViewModel::startMoveMode,
            onDismiss = { schoolViewModel.openCardDetail(null) }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.GENERATOR -> if (selected) Icons.Filled.AutoFixHigh else Icons.Outlined.AutoFixHigh
    AppTab.TIMETABLE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.SCHOOL -> if (selected) Icons.Filled.CalendarViewWeek else Icons.Outlined.CalendarViewWeek
    AppTab.RESOURCES -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    AppTab.SAVED -> if (selected) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks
}
