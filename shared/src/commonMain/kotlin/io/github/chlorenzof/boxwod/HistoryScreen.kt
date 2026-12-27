package io.github.chlorenzof.boxwod

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun category(rx: Boolean) = if (rx) "Rx" else "Escalado"

@Composable
fun HistoryScreen(results: List<Result>, onOpen: (Result) -> Unit, onBack: () -> Unit) {
    OnBack(onBack)
    val tones = LocalTones.current
    val bests = remember(results) { results.bests() }
    val bestIds = remember(bests) { bests.map { it.id }.toSet() }
    Column(Modifier.fillMaxSize()) {
        GlyphButton(Glyph.Back, "Volver", Modifier.padding(start = 12.dp, top = 8.dp), onClick = onBack)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 24.dp)) {
            item { Label("Historial", size = 60.sp, bold = true) }
            if (results.isEmpty()) item {
                Label("Todavía no hay resultados. Termina un entrenamiento y guárdalo para verlo aquí.", color = tones.muted)
            }
            if (bests.isNotEmpty()) {
                item { SectionTitle("Marcas personales") }
                items(bests, key = { "best-${it.id}" }) { r ->
                    ResultRow(r.title, "${category(r.rx)} · ${formatDate(r.id)}", r.score.label) { onOpen(r) }
                }
            }
            if (results.isNotEmpty()) {
                item { SectionTitle("Todos los resultados") }
                items(results, key = { it.id }) { r ->
                    val mark = if (r.id in bestIds) " · Tu mejor marca" else ""
                    ResultRow(r.title, "${formatDate(r.id)} · ${category(r.rx)}$mark", r.score.label) { onOpen(r) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Label(text, Modifier.padding(top = 22.dp, bottom = 4.dp), size = 24.sp, bold = true)
}

@Composable
private fun ResultRow(title: String, detail: String, score: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Label(title, size = 24.sp, bold = true)
                Label(detail, size = 17.sp, color = LocalTones.current.muted)
            }
            Label(score, size = 26.sp, bold = true)
        }
        Divider()
    }
}

@Composable
fun ResultScreen(result: Result, isBest: Boolean, onRepeat: () -> Unit, onDelete: () -> Unit, onBack: () -> Unit) {
    OnBack(onBack)
    val tones = LocalTones.current
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        GlyphButton(Glyph.Back, "Volver", Modifier.padding(start = 12.dp, top = 8.dp), onClick = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Label(result.title, size = 48.sp, bold = true)
            Label("${formatDate(result.id)} · ${category(result.rx)}", color = tones.muted)
            Spacer(Modifier.height(20.dp))
            Label(result.score.label, size = 64.sp, bold = true)
            if (isBest) Label("Tu mejor marca", size = 22.sp, bold = true)
            Spacer(Modifier.height(20.dp))
            result.workout.blocks.forEach { Label("${it.mode.title}: ${it.summary}", size = 22.sp) }
            if (result.note.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Label(result.note, size = 20.sp, color = tones.muted)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            PrimaryButton("Repetir entrenamiento", onClick = onRepeat)
            TextButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Label("Eliminar resultado")
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Label("¿Eliminar este resultado?", size = 28.sp, bold = true) },
            text = { Label("No se puede deshacer.") },
            confirmButton = { TextButton(onClick = onDelete) { Label("Eliminar", bold = true) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Label("Cancelar", bold = true) } },
        )
    }
}
