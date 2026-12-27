package io.github.chlorenzof.boxwod

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private sealed interface Screen {
    data object Home : Screen
    data class Setup(val mode: Mode) : Screen
    data object Mix : Screen
    data object History : Screen
    data class Detail(val result: Result) : Screen
    data class Timer(val session: Session, val from: Screen, val name: String) : Screen
}

@Composable
fun App() {
    var palette by remember {
        val saved = loadPref("palette")
        mutableStateOf(Palette.entries.find { it.name == saved } ?: Palette.Light)
    }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    // Los ajustes de cada modo se conservan al volver al inicio.
    val setups = remember {
        mutableStateMapOf<Mode, Workout>().apply {
            Mode.entries.forEach { put(it, Workout(listOf(Block.default(it)))) }
        }
    }
    var mix by remember {
        mutableStateOf(Workout(listOf(Block(Mode.Emom, 60, rounds = 5), Block(Mode.Amrap, 6 * 60))))
    }
    LaunchedEffect(Unit) { VOICES.forEach { loadVoice(it) } }
    val store = remember { ResultStore() }
    fun start(workout: Workout, from: Screen, name: String = "") {
        primeSound()
        screen = Screen.Timer(Session(workout), from, name)
    }
    fun save(result: Result): String? {
        val previous = store.results.bests().find { it.markKey == result.markKey }
        if (!store.add(result)) return null
        return when {
            result.markKey == null || result.score.isEmpty -> "Resultado guardado."
            previous == null -> "Guardado. Es tu primera marca en ${result.name}."
            result.score.beats(previous.score) -> "¡Nueva marca personal! Antes: ${previous.score.label}."
            else -> "Guardado. Tu mejor marca sigue siendo ${previous.score.label}."
        }
    }

    when (val s = screen) {
        is Screen.Timer -> TimerScreen(
            session = s.session,
            palette = palette,
            name = s.name,
            onSave = ::save,
            onRepeat = { start(s.session.workout, s.from, it) },
            onExit = { screen = s.from },
        )
        else -> TimerTheme(palette.base) {
            SystemBarIcons(dark = LocalTones.current.isLight)
            Box(
                Modifier.fillMaxSize().background(LocalTones.current.background).safeDrawingPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                    when (s) {
                        is Screen.Setup -> SetupScreen(
                            mode = s.mode,
                            workout = setups.getValue(s.mode),
                            onChange = { setups[s.mode] = it },
                            onStart = { start(setups.getValue(s.mode), s) },
                            onBack = { screen = Screen.Home },
                        )
                        Screen.Mix -> MixScreen(
                            workout = mix,
                            onChange = { mix = it },
                            onStart = { start(mix, s) },
                            onBack = { screen = Screen.Home },
                        )
                        Screen.History -> HistoryScreen(
                            results = store.results,
                            onOpen = { screen = Screen.Detail(it) },
                            onBack = { screen = Screen.Home },
                        )
                        is Screen.Detail -> ResultScreen(
                            result = s.result,
                            isBest = store.results.bests().any { it.id == s.result.id },
                            onRepeat = { start(s.result.workout, Screen.History, s.result.name) },
                            onDelete = { if (store.remove(s.result.id)) screen = Screen.History },
                            onBack = { screen = Screen.History },
                        )
                        else -> HomeScreen(
                            palette = palette,
                            onPalette = { palette = it; savePref("palette", it.name) },
                            summaries = setups.mapValues { it.value.blocks.first().summary },
                            mixSummary = mix.blocks.joinToString(" + ") { it.mode.title },
                            onMode = { screen = Screen.Setup(it) },
                            onMix = { screen = Screen.Mix },
                            historySummary = when (val n = store.results.size) {
                                0 -> "Tus resultados y marcas personales"
                                1 -> "1 resultado"
                                else -> "$n resultados"
                            },
                            onHistory = { screen = Screen.History },
                        )
                    }
                }
            }
        }
    }
}
