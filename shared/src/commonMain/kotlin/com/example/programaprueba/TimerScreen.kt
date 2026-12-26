package com.example.programaprueba

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val VOICE_30 = "files/voz_30.wav"
private const val VOICE_10 = "files/voz_10.wav"
private const val VOICE_HALF = "files/voz_mitad.wav"
val VOICES = listOf(VOICE_30, VOICE_10, VOICE_HALF)

/** Los avisos de tiempo son hablados; si la voz no ha cargado, suena un pitido. */
private suspend fun play(cue: Cue) = when (cue) {
    Cue.Left30 -> if (playVoice(VOICE_30)) Unit else beep(880, 400)
    Cue.Left10 -> if (playVoice(VOICE_10)) Unit else notes(880, 880)
    Cue.Half -> if (playVoice(VOICE_HALF)) Unit else notes(784, 988, 1319)
    Cue.Count -> beep(660, 140)
    Cue.Work -> beep(1175, 550)
    Cue.Rest -> beep(440, 550)
    Cue.Finish -> beep(1175, 1300)
}

private suspend fun notes(vararg frequencies: Int) = frequencies.forEachIndexed { i, frequency ->
    if (i > 0) delay(210)
    beep(frequency, 160)
}

@Composable
fun TimerScreen(session: Session, palette: Palette, onRepeat: () -> Unit, onExit: () -> Unit) {
    var running by remember(session) { mutableStateOf(true) }
    val sounds = rememberCoroutineScope()
    var confirmExit by remember(session) { mutableStateOf(false) }

    LaunchedEffect(session, running) {
        var last = nowMs()
        while (running && !session.finished) {
            delay(30)
            val now = nowMs()
            // Si la app estuvo en segundo plano puede haber varios avisos: suena solo uno.
            session.tick(now - last).toPlay()?.let { sounds.launch { play(it) } }
            last = now
        }
    }

    TimerTheme(if (session.finished) palette.base else palette.forPhase(session.current.phase)) {
        val tones = LocalTones.current
        val background by animateColorAsState(tones.background)
        SystemBarIcons(dark = tones.isLight)
        val exit = {
            if (session.finished) onExit() else {
                running = false
                confirmExit = true
            }
        }
        OnBack(exit)

        Box(Modifier.fillMaxSize().background(background).safeDrawingPadding()) {
            if (session.finished) {
                Finished(session, onRepeat, onExit)
            } else {
                KeepScreenOn()
                Running(
                    session = session,
                    running = running,
                    onToggle = { primeSound(); running = !running },
                    onNext = { session.advance().let { sounds.launch { play(it) } } },
                    onExit = exit,
                )
            }
        }

        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Label("¿Salir del entrenamiento?", size = 28.sp, bold = true) },
                text = { Label("El tiempo está en pausa. Si sales, se pierde el progreso.") },
                confirmButton = { TextButton(onClick = onExit) { Label("Salir", bold = true) } },
                dismissButton = {
                    TextButton(onClick = { confirmExit = false; running = true }) { Label("Seguir", bold = true) }
                },
            )
        }
    }
}

@Composable
private fun Running(session: Session, running: Boolean, onToggle: () -> Unit, onNext: () -> Unit, onExit: () -> Unit) {
    val forTime = session.current.mode == Mode.ForTime
    val exit: @Composable () -> Unit = { GlyphButton(Glyph.Close, "Salir", size = 52.dp, outlined = true, onClick = onExit) }
    val toggle: @Composable () -> Unit = {
        GlyphButton(
            if (running) Glyph.Pause else Glyph.Play,
            if (running) "Pausar" else "Continuar",
            size = 68.dp,
            filled = true,
            onClick = onToggle,
        )
    }
    val skip: @Composable () -> Unit = {
        GlyphButton(Glyph.Skip, "Saltar al siguiente", size = 52.dp, outlined = true, onClick = onNext)
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val textSize = (minOf(maxWidth, maxHeight).value * 0.085f).coerceIn(26f, 60f).sp
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Status(session, running, textSize)
                    BigTime(session, Modifier.weight(1f).fillMaxWidth().padding(top = 14.dp))
                }
                Column(
                    Modifier.width(if (forTime) 112.dp else 68.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (forTime) PrimaryButton("Terminé", onClick = onNext)
                    skip()
                    toggle()
                    exit()
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Status(session, running, textSize)
                BigTime(session, Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp))
                if (forTime) {
                    PrimaryButton("Terminé", onClick = onNext)
                    Spacer(Modifier.height(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    exit()
                    toggle()
                    skip()
                }
            }
        }
    }
}

/** Fase, ronda, qué sigue y barra de progreso, en el mínimo espacio. */
@Composable
private fun Status(session: Session, running: Boolean, textSize: TextUnit) {
    val tones = LocalTones.current
    val s = session.current
    val next = session.next
    val duration = s.durationMs
    val blocks = session.workout.blocks
    val name = (s.mode ?: blocks[s.block].mode).title
    val title = when {
        !running -> "En pausa"
        s.phase == Phase.Work && s.mode != Mode.Tabata -> name
        else -> s.phase.label
    }
    val position = if (blocks.size > 1) "Bloque ${s.block + 1} de ${blocks.size}: $name" else name
    val upcoming = when {
        s.mode == Mode.ForTime && duration != null -> "Límite ${clock((duration / 1000).toInt())}"
        next == null -> if (s.rounds > 1) "Última ronda" else ""
        next.phase == Phase.Rest -> "Sigue: descanso ${clock((next.durationMs!! / 1000).toInt())}"
        next.block != s.block || s.phase != Phase.Work -> "Sigue: ${next.mode!!.title}"
        else -> ""
    }
    // Sin límite, la barra se llena una vez por minuto.
    val progress = if (duration == null) session.elapsedMs % 60_000 / 60_000f else session.elapsedMs / duration.toFloat()
    val filled = if (s.mode == Mode.ForTime) progress else 1f - progress

    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(title, Modifier.weight(1f), size = textSize, bold = true, maxLines = 1)
        if (s.rounds > 1) Label("Ronda ${s.round} de ${s.rounds}", size = textSize, bold = true, maxLines = 1)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(if (position == title) "" else position, Modifier.weight(1f), size = textSize * 0.62f, color = tones.muted, maxLines = 1)
        Label(upcoming, size = textSize * 0.62f, color = tones.muted, maxLines = 1)
    }
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(tones.line)) {
        Box(Modifier.fillMaxWidth(filled.coerceIn(0f, 1f)).fillMaxHeight().background(tones.accent))
    }
}

/** Alto de los dígitos de Barlow Condensed respecto al tamaño de letra. */
private const val DIGIT_HEIGHT = 0.7f
private const val LINE_GAP = 0.1f

/** Tiempo al mayor tamaño que quepa, en una línea o con los segundos debajo. */
@Composable
private fun BigTime(session: Session, modifier: Modifier) {
    val s = session.current
    val duration = s.durationMs
    val seconds = if (s.mode == Mode.ForTime || duration == null) session.elapsedMs / 1000
    else (duration - session.elapsedMs + 999) / 1000
    val full = clock(seconds.toInt())
    val text = if (seconds < 60) "$seconds" else full

    val measurer = rememberTextMeasurer()
    val style = TabularDigits.copy(
        fontFamily = LocalFont.current,
        fontWeight = FontWeight.SemiBold,
        color = LocalTones.current.ink,
    )
    Canvas(modifier.semantics { contentDescription = full }) {
        val reference = 100f
        fun measure(line: String, px: Float) = measurer.measure(line, style.copy(fontSize = px.toSp()), maxLines = 1, softWrap = false)
        fun fit(lines: List<String>): Float {
            // Se mide con ceros y al menos dos cifras para que el tamaño no salte al contar.
            val widest = lines.maxOf { line ->
                measure(line.replace(Regex("\\d"), "0").padStart(2, '0'), reference).size.width
            }
            val heightEm = lines.size * DIGIT_HEIGHT + (lines.size - 1) * LINE_GAP
            return minOf(size.width / widest * reference, size.height / heightEm)
        }
        val options = listOf(listOf(text), listOf(text.substringBeforeLast(':'), text.substringAfterLast(':')))
            .take(if (':' in text) 2 else 1)
        val lines = options.maxBy(::fit)
        val px = fit(lines)
        val height = px * (lines.size * DIGIT_HEIGHT + (lines.size - 1) * LINE_GAP)
        lines.forEachIndexed { i, line ->
            val layout = measure(line, px)
            val baseline = (size.height - height) / 2 + px * (DIGIT_HEIGHT * (i + 1) + LINE_GAP * i)
            drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2, baseline - layout.firstBaseline))
        }
    }
}
@Composable
private fun Finished(session: Session, onRepeat: () -> Unit, onExit: () -> Unit) {
    val tones = LocalTones.current
    val blocks = session.workout.blocks
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxHeight().padding(24.dp)) {
            Spacer(Modifier.weight(1f))
            Label("¡Terminado!", size = 60.sp, bold = true)
            Label(clock((session.trainedMs / 1000).toInt()), size = 110.sp, bold = true)
            Label("Tiempo total de entrenamiento", size = 20.sp, color = tones.muted)
            if (blocks.size > 1) {
                Spacer(Modifier.height(20.dp))
                session.marks.forEach { (block, ms) ->
                    Label("Bloque ${block + 1}, For Time: ${clock((ms / 1000).toInt())}", size = 22.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton("Repetir", onClick = onRepeat)
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth().height(60.dp)) { Label("Volver", size = 22.sp, bold = true) }
        }
    }
}
