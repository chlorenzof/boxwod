package io.github.chlorenzof.boxwod

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Resumen del entrenamiento y formulario para guardarlo. [onSave] devuelve el mensaje, o null si falló. */
@Composable
fun FinishedScreen(
    session: Session,
    initialName: String,
    onSave: (Result) -> String?,
    onRepeat: (name: String) -> Unit,
    onExit: () -> Unit,
) {
    val tones = LocalTones.current
    val blocks = session.workout.blocks
    val kind = session.workout.scoreKind
    var name by remember { mutableStateOf(initialName) }
    var rounds by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var rx by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val score = if (kind == ScoreKind.Time) session.timeScore()
    else Score(kind, rounds = rounds.toIntOrNull() ?: 0, reps = reps.toIntOrNull() ?: 0)

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 24.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp)) {
                Label("¡Terminado!", size = 48.sp, bold = true)
                Label(
                    if (kind == ScoreKind.Time) score.label else clock((session.trainedMs / 1000).toInt()),
                    size = 76.sp,
                    bold = true,
                )
                Label(
                    when {
                        kind != ScoreKind.Time -> "Tiempo total de entrenamiento"
                        !score.completed -> "Se acabó el tiempo antes de terminar"
                        blocks.size > 1 -> "Tu tiempo en For Time"
                        else -> "Tu tiempo"
                    },
                    color = tones.muted,
                )
                Spacer(Modifier.height(20.dp))
                val message = saved
                if (message != null) {
                    Label(message, size = 26.sp, bold = true)
                } else {
                    if (kind != ScoreKind.Time) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (kind == ScoreKind.Rounds) {
                                Field("Rondas", rounds, { rounds = it }, Modifier.weight(1f), number = true)
                            }
                            Field(
                                if (kind == ScoreKind.Rounds) "Reps extra" else "Reps totales (opcional)",
                                reps, { reps = it }, Modifier.weight(1f), number = true,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    Field("Nombre del WOD", name, { name = it }, hint = "Por ejemplo, Cindy")
                    Label(
                        "Con nombre, la app compara tus marcas cuando lo repitas.",
                        Modifier.padding(top = 4.dp),
                        size = 16.sp,
                        color = tones.muted,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Choice("Rx", rx) { rx = true }
                        Choice("Escalado", !rx) { rx = false }
                    }
                    Spacer(Modifier.height(16.dp))
                    Field("Nota", note, { note = it }, hint = "Pesos, ejercicios, sensaciones")
                }
                Spacer(Modifier.height(16.dp))
            }
            if (failed) Label("No se pudo guardar. Revisa si el navegador está en modo privado o sin espacio.")
            Column(Modifier.padding(vertical = 10.dp)) {
                if (saved == null) {
                    PrimaryButton("Guardar resultado") {
                        saved = onSave(Result(epochMs(), name.trim(), session.workout, score, rx, note.trim()))
                        failed = saved == null
                    }
                } else {
                    PrimaryButton("Listo", onClick = onExit)
                }
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onRepeat(name.trim()) }, modifier = Modifier.weight(1f).height(52.dp)) { Label("Repetir", bold = true) }
                    if (saved == null) {
                        TextButton(onClick = onExit, modifier = Modifier.weight(1f).height(52.dp)) { Label("Salir sin guardar", bold = true) }
                    }
                }
            }
        }
    }
}
