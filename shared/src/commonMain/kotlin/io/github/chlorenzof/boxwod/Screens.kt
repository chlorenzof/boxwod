package io.github.chlorenzof.boxwod

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chlorenzof.boxwod.resources.Res
import io.github.chlorenzof.boxwod.resources.logo
import org.jetbrains.compose.resources.painterResource

/** Subir con cada avance: permite comprobar qué versión se está probando. */
const val APP_VERSION = "0.9"

@Composable
fun HomeScreen(
    palette: Palette,
    onPalette: (Palette) -> Unit,
    summaries: Map<Mode, String>,
    mixSummary: String,
    onMode: (Mode) -> Unit,
    onMix: () -> Unit,
    historySummary: String,
    onHistory: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(Res.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(38.dp),
                colorFilter = ColorFilter.tint(LocalTones.current.ink),
            )
            Label("BoxWOD", Modifier.weight(1f).padding(start = 6.dp), size = 22.sp, bold = true)
            Palette.entries.forEach { PaletteSwatch(it, it == palette) { onPalette(it) } }
        }
        Spacer(Modifier.height(20.dp))
        Mode.entries.forEach { mode ->
            HomeRow(mode.title, summaries.getValue(mode)) { onMode(mode) }
            Divider()
        }
        HomeRow("Mezcla", mixSummary, onMix)
        Divider()
        HomeRow("Historial", historySummary, onHistory)
        Divider()
        apkUrl?.let { url ->
            val uriHandler = LocalUriHandler.current
            Label(
                "Descargar para Android (APK)",
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { uriHandler.openUri(url) }
                    .padding(vertical = 16.dp),
                size = 22.sp,
                bold = true,
            )
            Divider()
        }
        Label("Versión $APP_VERSION", Modifier.padding(top = 14.dp), size = 16.sp, color = LocalTones.current.muted)
    }
}

@Composable
private fun HomeRow(title: String, summary: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp)
    ) {
        Label(title, size = 54.sp, bold = true)
        Label(summary, size = 19.sp, color = LocalTones.current.muted)
    }
}

@Composable
private fun PaletteSwatch(option: Palette, selected: Boolean, onClick: () -> Unit) {
    val tones = LocalTones.current
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .width(58.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .border(2.dp, if (selected) tones.ink else tones.line, CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(option.base.background)
                .border(1.dp, tones.muted, CircleShape)
        )
        Spacer(Modifier.height(4.dp))
        Label(option.label, size = 15.sp, color = if (selected) tones.ink else tones.muted, bold = selected)
    }
}

/** Estructura común de las pantallas de ajustes: título, contenido y botón fijo abajo. */
@Composable
private fun SetupFrame(
    title: String,
    hint: String,
    totalSec: Int?,
    canStart: Boolean,
    onStart: () -> Unit,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    OnBack(onBack)
    Column(Modifier.fillMaxSize()) {
        GlyphButton(Glyph.Back, "Volver", Modifier.padding(start = 12.dp, top = 8.dp), onClick = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Label(title, size = 60.sp, bold = true)
            Label(hint, size = 19.sp, color = LocalTones.current.muted)
            Spacer(Modifier.height(16.dp))
            content()
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Label(
                if (totalSec == null) "Duración: hasta que termines" else "Duración: ${clock(totalSec)}",
                size = 19.sp,
                color = LocalTones.current.muted,
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Empezar", enabled = canStart, onClick = onStart)
        }
    }
}

@Composable
private fun BlockFields(block: Block, onChange: (Block) -> Unit) {
    val rounds: @Composable () -> Unit = {
        Stepper("Rondas", "${block.rounds}", block.rounds > 1, block.rounds < 99) { up ->
            onChange(block.copy(rounds = (block.rounds + if (up) 1 else -1).coerceIn(1, 99)))
        }
    }
    val time: @Composable (String, Int, String?) -> Unit = { label, min, zero ->
        TimeStepper(label, block.workSec, min, zeroText = zero) { onChange(block.copy(workSec = it)) }
    }
    when (block.mode) {
        Mode.Tabata -> {
            time("Trabajo", 5, null)
            Divider()
            TimeStepper("Descanso", block.restSec, 0) { onChange(block.copy(restSec = it)) }
            Divider()
            rounds()
        }
        Mode.Amrap -> time("Tiempo", 5, null)
        Mode.Emom -> {
            time("Cada", 5, null)
            Divider()
            rounds()
        }
        Mode.ForTime -> time("Tiempo límite", 0, "Sin límite")
    }
}

@Composable
fun SetupScreen(mode: Mode, workout: Workout, onChange: (Workout) -> Unit, onStart: () -> Unit, onBack: () -> Unit) {
    SetupFrame(mode.title, mode.hint, workout.totalSec, true, onStart, onBack) {
        BlockFields(workout.blocks.first()) { onChange(workout.copy(blocks = listOf(it))) }
        Divider()
        TimeStepper("Antes de empezar", workout.prepSec, 0, 300) { onChange(workout.copy(prepSec = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixScreen(workout: Workout, onChange: (Workout) -> Unit, onStart: () -> Unit, onBack: () -> Unit) {
    val tones = LocalTones.current
    val blocks = workout.blocks
    var open by remember { mutableIntStateOf(-1) }

    SetupFrame("Mezcla", "Combina bloques en el orden que quieras", workout.totalSec, blocks.isNotEmpty(), onStart, onBack) {
        blocks.forEachIndexed { i, block ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) { open = if (open == i) -1 else i }
                        .padding(vertical = 12.dp)
                ) {
                    Label("${i + 1}. ${block.mode.title}", size = 30.sp, bold = true)
                    Label(block.summary, size = 18.sp, color = tones.muted)
                }
                GlyphButton(Glyph.Up, "Subir bloque ${i + 1}", enabled = i > 0) {
                    onChange(workout.copy(blocks = blocks.toMutableList().apply { add(i - 1, removeAt(i)) }))
                    open = -1
                }
                GlyphButton(Glyph.Close, "Quitar bloque ${i + 1}") {
                    onChange(workout.copy(blocks = blocks.filterIndexed { j, _ -> j != i }))
                    open = -1
                }
            }
            if (open == i) {
                BlockFields(block) { edited ->
                    onChange(workout.copy(blocks = blocks.mapIndexed { j, b -> if (j == i) edited else b }))
                }
            }
            Divider()
        }
        Spacer(Modifier.height(16.dp))
        Label("Añadir bloque", size = 19.sp, color = tones.muted)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Mode.entries.forEach { mode ->
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, tones.ink, RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) {
                            onChange(workout.copy(blocks = blocks + Block.default(mode)))
                            open = blocks.size
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Label(mode.title, size = 20.sp, bold = true) }
            }
        }
        Spacer(Modifier.height(12.dp))
        TimeStepper("Descanso entre bloques", workout.betweenSec, 0, 900) { onChange(workout.copy(betweenSec = it)) }
        Divider()
        TimeStepper("Antes de empezar", workout.prepSec, 0, 300) { onChange(workout.copy(prepSec = it)) }
    }
}
