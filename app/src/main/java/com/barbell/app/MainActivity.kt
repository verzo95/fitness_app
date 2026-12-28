package com.barbell.app

import android.Manifest.permission.POST_NOTIFICATIONS
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                AppViewModel(
                    store = StateStore(File(filesDir, "state.json")),
                    onRestChange = RestAlarm(applicationContext)::set,
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BarbellTheme {
                Surface(Modifier.fillMaxSize()) {
                    BarbellApp(viewModel.state, viewModel::update)
                }
            }
        }
    }
}

private enum class Screen { HOME, SETTINGS, WORKOUT, SUMMARY, HISTORY, PLAN, LIBRARY }

@Composable
private fun BarbellApp(state: AppState, update: ((AppState) -> AppState) -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val goHome = { screen = Screen.HOME }
    val workout = state.active
    /** Which training is being changed. */
    var training by rememberSaveable { mutableStateOf(Training.A) }
    val openPlan = { chosen: Training ->
        training = chosen
        screen = Screen.PLAN
    }
    val goBack = { screen = if (screen == Screen.LIBRARY) Screen.PLAN else Screen.HOME }
    val askForNotifications = rememberLauncherForActivityResult(RequestPermission()) {}

    BackHandler(enabled = screen != Screen.HOME, onBack = goBack)

    when {
        screen == Screen.SETTINGS -> SettingsScreen(
            state = state,
            update = update,
            onOpenPlan = openPlan,
            onBack = goHome,
        )

        screen == Screen.WORKOUT && workout != null -> WorkoutScreen(
            state = state,
            workout = workout,
            onTapSet = { exercise, index ->
                update { it.tapSet(exercise, index, System.currentTimeMillis()) }
            },
            onStopRest = { update { it.stopRest() } },
            onFinish = {
                update { it.finishWorkout(System.currentTimeMillis()) }
                screen = Screen.SUMMARY
            },
            onDiscard = {
                update { it.discardWorkout() }
                goHome()
            },
            onBack = goHome,
        )

        screen == Screen.SUMMARY && state.history.isNotEmpty() -> SummaryScreen(state, onBack = goHome)

        screen == Screen.HISTORY -> HistoryScreen(state, onBack = goHome)

        screen == Screen.PLAN -> PlanScreen(
            state = state,
            training = training,
            onTrainingChange = { training = it },
            update = update,
            onOpenLibrary = { screen = Screen.LIBRARY },
            onBack = goBack,
        )

        screen == Screen.LIBRARY -> LibraryScreen(
            state = state,
            training = training,
            onToggle = { exercise -> update { it.toggle(training, exercise) } },
            onBack = goBack,
        )
        else -> HomeScreen(
            state = state,
            onOpenHistory = { screen = Screen.HISTORY },
            onOpenSettings = { screen = Screen.SETTINGS },
            onOpenWorkout = {
                // Android shows this question once or twice at most, and never after a yes.
                if (state.restSeconds + state.lightRestSeconds > 0) askForNotifications.launch(POST_NOTIFICATIONS)
                update { it.startWorkout() }
                screen = Screen.WORKOUT
            },
            onChooseNext = { chosen -> update { it.copy(next = chosen) } },
            onOpenPlan = openPlan,
        )
    }
}

@Composable
private fun BarbellTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors =
        if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors, content = content)
}
