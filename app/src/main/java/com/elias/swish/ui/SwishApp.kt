package com.elias.swish.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elias.swish.R
import com.elias.swish.schedule.Activity
import com.elias.swish.schedule.Kind
import com.elias.swish.schedule.Schedule
import com.elias.swish.schedule.ScheduledWorkout
import com.elias.swish.ui.agenda.AgendaScreen
import com.elias.swish.ui.camera.rememberCameraPermission
import com.elias.swish.ui.lifting.LiftingViewModel
import com.elias.swish.ui.lifting.ProgramActions
import com.elias.swish.ui.lifting.WorkoutEditScreen
import com.elias.swish.ui.lifting.WorkoutListScreen
import com.elias.swish.ui.lifting.WorkoutRunScreen
import com.elias.swish.ui.lifting.WorkoutSummaryScreen
import com.elias.swish.ui.screens.HistoryScreen
import com.elias.swish.ui.screens.HomeScreen
import com.elias.swish.ui.screens.RecordingScreen
import com.elias.swish.ui.screens.SetupScreen
import com.elias.swish.ui.screens.SummaryScreen
import java.time.LocalDate

@Composable
fun SwishApp(
    vm: SwishViewModel = viewModel(),
    lifting: LiftingViewModel = viewModel(),
) {
    // rememberSaveable mantém a tela atual quando o celular gira ou o app volta do fundo.
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    val camera = rememberCameraPermission()
    // Lista do banco; o collect só fica ativo enquanto o app está visível.
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val modelStatus by vm.detection.status.collectAsStateWithLifecycle()
    val workouts by lifting.workouts.collectAsStateWithLifecycle()
    val programs by lifting.programs.collectAsStateWithLifecycle()
    val activeProgram by lifting.activeProgram.collectAsStateWithLifecycle()
    val workoutLogs by lifting.logs.collectAsStateWithLifecycle()

    // Botão/gesto de voltar do Android. No Início fica desligado e o Android fecha o app.
    BackHandler(enabled = screen != Screen.Home) {
        when (screen) {
            Screen.Summary -> Unit // ignora: precisa escolher Salvar ou Descartar
            Screen.Recording -> {
                vm.discardTraining()
                screen = Screen.Setup
            }
            else -> screen = screen.parent ?: Screen.Home
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (screen.showsBottomBar) {
                BottomBar(current = screen.tab, onSelect = { screen = it.root })
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (screen) {
            Screen.Home -> HomeScreen(
                sessions,
                onStartTraining = { screen = Screen.Setup },
                onOpenHistory = { screen = Screen.History },
                shotDays = vm.shotDays,
                onToggleShotDay = vm::toggleShotDay,
                modifier = modifier,
            )
            Screen.History -> HistoryScreen(sessions, onBack = { screen = Screen.Home }, modifier)
            Screen.Setup -> SetupScreen(
                cameraGranted = camera.granted,
                onRequestCamera = camera.request,
                analyzer = vm.detection.analyzer,
                frames = vm.detection.frames,
                modelStatus = modelStatus,
                rim = vm.rim,
                onRimMarked = vm::markRim,
                onClearRim = vm::clearRim,
                recordVideo = vm.recordVideo,
                onRecordVideoChange = vm::updateRecordVideo,
                onBack = { screen = Screen.Home },
                onStartRecording = {
                    vm.startTraining()
                    screen = Screen.Recording
                },
                modifier = modifier,
            )
            Screen.Recording -> RecordingScreen(
                counter = vm.counter,
                elapsedSeconds = vm.elapsedSeconds,
                paused = vm.paused,
                analyzer = vm.detection.analyzer,
                videoCapture = if (vm.recordVideo) vm.videoCapture else null,
                onCameraReady = vm::onRecordingCameraReady,
                frames = vm.detection.frames,
                modelStatus = modelStatus,
                rim = vm.rim,
                onShot = vm::recordShot,
                onUndo = vm::undoShot,
                onTogglePause = vm::togglePause,
                onFinish = {
                    vm.finishTraining()
                    screen = Screen.Summary
                },
                modifier = modifier,
            )
            Screen.Summary -> SummaryScreen(
                counter = vm.counter,
                elapsedSeconds = vm.elapsedSeconds,
                previous = sessions.firstOrNull(),
                videoSaved = vm.videoSaved,
                onDiscard = {
                    vm.discardTraining()
                    screen = Screen.Home
                },
                onSave = {
                    vm.saveTraining()
                    screen = Screen.History
                },
                modifier = modifier,
            )
            Screen.Workouts -> WorkoutListScreen(
                workouts = workouts,
                programs = programs,
                activeProgram = activeProgram,
                programActions = ProgramActions(
                    onActivate = lifting::activateProgram,
                    onArchive = lifting::archiveProgram,
                    onUnarchive = lifting::unarchiveProgram,
                    onRename = lifting::renameProgram,
                    onDelete = lifting::deleteProgram,
                ),
                logs = workoutLogs,
                showingDone = lifting.listShowsDone,
                onShowingDoneChange = { lifting.listShowsDone = it },
                onStart = {
                    lifting.startWorkout(it)
                    screen = Screen.WorkoutInProgress
                },
                onOpenDone = {
                    lifting.openSummary(it)
                    screen = Screen.WorkoutSummary
                },
                onImport = lifting::importText,
                onEdit = {
                    lifting.startEdit(it)
                    screen = Screen.WorkoutEdit
                },
                onDelete = lifting::deleteWorkout,
                onDeleteDone = lifting::deleteLog,
                onShareReport = lifting::shareReport,
                onSaveReport = lifting::saveReport,
                modifier = modifier,
            )
            Screen.WorkoutInProgress -> {
                val run = lifting.run
                if (run == null) {
                    // O Android fechou o app no meio do treino e a tela voltou sem ele: volta para a lista.
                    LaunchedEffect(Unit) { screen = Screen.Workouts }
                } else {
                    WorkoutRunScreen(
                        run = run,
                        countdown = lifting.countdown,
                        now = lifting.now,
                        onEdit = lifting::edit,
                        onToggleSet = lifting::toggleSet,
                        onStartTimedSet = lifting::startTimedSet,
                        onAdjustRest = lifting::adjustRest,
                        onDismissCountdown = lifting::dismissCountdown,
                        onStopHold = lifting::stopHold,
                        onRir = lifting::setRir,
                        howTo = lifting.howTo,
                        onOpenHowTo = lifting::openHowTo,
                        onCloseHowTo = lifting::closeHowTo,
                        onFinish = {
                            lifting.finishWorkout()
                            screen = Screen.WorkoutSummary
                        },
                        onLeave = {
                            lifting.leaveWorkout()
                            screen = Screen.Workouts
                        },
                        modifier = modifier,
                    )
                }
            }
            Screen.WorkoutEdit -> {
                val edit = lifting.edit
                if (edit == null) {
                    LaunchedEffect(Unit) { screen = Screen.Workouts }
                } else {
                    WorkoutEditScreen(
                        edit = edit,
                        onChange = lifting::changeDraft,
                        onSave = {
                            if (lifting.saveEdit()) {
                                screen = Screen.Workouts
                            }
                        },
                        onCancel = {
                            lifting.cancelEdit()
                            screen = Screen.Workouts
                        },
                        modifier = modifier,
                    )
                }
            }
            Screen.Agenda -> {
                val schedule = remember(workouts, vm.shotDays) {
                    Schedule(workouts.map { ScheduledWorkout(it.workout.name, it.workout.order, it.workout.days) }, vm.shotDays)
                }
                val activities = remember(sessions, workoutLogs) {
                    sessions.map { Activity(Kind.Shots, it.date) } +
                        workoutLogs.mapNotNull { log ->
                            log.workout.performedAt?.let { Activity(Kind.Lifting, it.toLocalDate(), log.workout.name, log.workout.order) }
                        }
                }
                AgendaScreen(
                    schedule = schedule,
                    activities = activities,
                    today = LocalDate.now(),
                    onStart = { planned ->
                        if (planned.kind == Kind.Shots) {
                            screen = Screen.Setup
                        } else {
                            // O treino marcado no dia, pela ordem ou pelo nome. Se sumiu, abre a lista.
                            val stored = workouts.firstOrNull { it.workout.order != null && it.workout.order == planned.order }
                                ?: workouts.firstOrNull { it.workout.name == planned.name }
                            if (stored != null) {
                                lifting.startWorkout(stored)
                                screen = Screen.WorkoutInProgress
                            } else {
                                screen = Screen.Workouts
                            }
                        }
                    },
                    modifier = modifier,
                )
            }
            Screen.WorkoutSummary -> {
                val done = lifting.summary
                if (done == null) {
                    LaunchedEffect(Unit) { screen = Screen.Workouts }
                } else {
                    WorkoutSummaryScreen(
                        workout = done,
                        onSaveJson = { uri, onDone -> lifting.saveJson(uri, done, onDone) },
                        onBack = {
                            lifting.closeSummary()
                            screen = Screen.Workouts
                        },
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        NavigationBarItem(
            selected = current == Tab.Shots,
            onClick = { onSelect(Tab.Shots) },
            icon = { Icon(painterResource(R.drawable.ic_ball), contentDescription = null) },
            label = { Text("Arremesso") },
            colors = colors,
        )
        NavigationBarItem(
            selected = current == Tab.Lifting,
            onClick = { onSelect(Tab.Lifting) },
            icon = { Icon(painterResource(R.drawable.ic_dumbbell), contentDescription = null) },
            label = { Text("Musculação") },
            colors = colors,
        )
        NavigationBarItem(
            selected = current == Tab.Agenda,
            onClick = { onSelect(Tab.Agenda) },
            icon = { Icon(painterResource(R.drawable.ic_calendar), contentDescription = null) },
            label = { Text("Agenda") },
            colors = colors,
        )
    }
}
