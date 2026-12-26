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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private fun play(cue: Cue) = when (cue) {
    Cue.Count -> beep(660, 140)
    Cue.Work -> beep(1175, 550)
    Cue.Rest -> beep(440, 550)
    Cue.Finish -> beep(1175, 1300)
}

@Composable
fun TimerScreen(session: Session, palette: Palette, onRepeat: () -> Unit, onExit: () -> Unit) {
    var running by remember(session) { mutableStateOf(true) }
    var confirmExit by remember(session) { mutableStateOf(false) }

    LaunchedEffect(session, running) {
        var last = nowMs()
        while (running && !session.finished) {
            delay(30)
            val now = nowMs()
            // Si la app estuvo en segundo plano puede haber varios avisos: suena solo el último.
            session.tick(now - last).lastOrNull()?.let(::play)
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
                    onNext = { play(session.advance()) },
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
    val controls: @Composable () -> Unit = {
        if (session.current.mode == Mode.ForTime) {
            PrimaryButton("Terminé", Modifier.widthIn(max = 360.dp), onClick = onNext)
            Spacer(Modifier.height(18.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphButton(Glyph.Close, "Salir", size = 60.dp, outlined = true, onClick = onExit)
            GlyphButton(
                if (running) Glyph.Pause else Glyph.Play,
                if (running) "Pausar" else "Continuar",
                size = 92.dp,
                filled = true,
                onClick = onToggle,
            )
            GlyphButton(Glyph.Skip, "Saltar al siguiente", size = 60.dp, outlined = true, onClick = onNext)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(20.dp)) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Dial(session, Modifier.weight(1.1f).fillMaxHeight())
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Heading(session, running)
                    Spacer(Modifier.height(20.dp))
                    controls()
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Heading(session, running)
                Dial(session, Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp))
                controls()
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun Heading(session: Session, running: Boolean) {
    val s = session.current
    val blocks = session.workout.blocks
    val name = (s.mode ?: blocks[s.block].mode).title
    val position = if (blocks.size > 1) "$name · bloque ${s.block + 1} de ${blocks.size}" else name
    val title = when {
        !running -> "En pausa"
        s.phase == Phase.Work && s.mode != Mode.Tabata -> s.mode!!.title
        else -> s.phase.label
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Label(position, size = 21.sp, color = LocalTones.current.muted, align = TextAlign.Center)
        Label(title, size = 56.sp, bold = true, align = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun Dial(session: Session, modifier: Modifier) {
    val tones = LocalTones.current
    val s = session.current
    val duration = s.durationMs
    val countUp = s.mode == Mode.ForTime
    val seconds = if (countUp || duration == null) session.elapsedMs / 1000 else (duration - session.elapsedMs + 999) / 1000
    // Sin límite, el anillo da una vuelta por minuto.
    val progress = if (duration == null) session.elapsedMs % 60_000 / 60_000f else session.elapsedMs / duration.toFloat()
    val sweep = 360f * if (countUp) progress else 1f - progress
    val next = session.next

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight, 620.dp)
        val text = clock(seconds.toInt())
        Canvas(Modifier.size(side)) {
            val stroke = size.width * 0.045f
            val inset = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(tones.line, 0f, 360f, false, inset, arc, style = Stroke(stroke))
            drawArc(tones.accent, -90f, sweep, false, inset, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val small = with(LocalDensity.current) { (side * 0.07f).toSp() }
            val big = with(LocalDensity.current) { (side * if (text.length > 5) 0.25f else 0.36f).toSp() }
            Label(if (s.rounds > 1) "Ronda ${s.round} de ${s.rounds}" else " ", size = small, bold = true)
            Label(text, size = big, bold = true, maxLines = 1)
            Label(
                when {
                    countUp && duration != null -> "Límite ${clock((duration / 1000).toInt())}"
                    next == null -> if (s.rounds > 1) "Última ronda" else " "
                    next.phase == Phase.Rest -> "Sigue: descanso ${clock((next.durationMs!! / 1000).toInt())}"
                    next.block != s.block || s.phase != Phase.Work -> "Sigue: ${next.mode!!.title}"
                    else -> " "
                },
                size = small,
                color = tones.muted,
            )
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
