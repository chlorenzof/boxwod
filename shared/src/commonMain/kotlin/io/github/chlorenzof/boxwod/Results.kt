package io.github.chlorenzof.boxwod

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ScoreKind { Time, Rounds, Reps }

@Serializable
data class Score(
    val kind: ScoreKind,
    val timeMs: Long = 0,
    /** false si se llegó al límite sin terminar. Solo se usa con [ScoreKind.Time]. */
    val completed: Boolean = true,
    val rounds: Int = 0,
    val reps: Int = 0,
) {
    /** Sin datos que comparar: no cuenta como marca. */
    val isEmpty get() = if (kind == ScoreKind.Time) !completed else rounds == 0 && reps == 0

    val label: String
        get() = when {
            kind == ScoreKind.Time -> clock((timeMs / 1000).toInt()).let { if (completed) it else "Límite $it" }
            isEmpty -> "Completado"
            kind == ScoreKind.Rounds && reps > 0 -> "$rounds rondas + $reps"
            kind == ScoreKind.Rounds -> "$rounds rondas"
            else -> "$reps reps"
        }

    fun beats(other: Score): Boolean = when {
        isEmpty -> false
        other.isEmpty -> true
        // Se compara en segundos, que es lo que se ve en pantalla.
        kind == ScoreKind.Time -> timeMs / 1000 < other.timeMs / 1000
        else -> compareValuesBy(this, other, Score::rounds, Score::reps) > 0
    }
}

@Serializable
data class Result(
    /** Momento en que se guardó; también lo identifica. */
    val id: Long,
    val name: String,
    val workout: Workout,
    val score: Score,
    val rx: Boolean = true,
    val note: String = "",
) {
    val title get() = name.ifBlank { workout.title }

    /** Solo se comparan resultados del mismo WOD con nombre, los mismos tiempos y la misma categoría. */
    val markKey get() = if (name.isBlank()) null else Triple(name.trim().lowercase(), workout.blocks, rx)
}

val Workout.title get() = blocks.joinToString(" + ") { it.mode.title }

/** Qué se anota según el entrenamiento. En una mezcla manda el For Time y después el AMRAP. */
val Workout.scoreKind: ScoreKind
    get() = when {
        blocks.any { it.mode == Mode.ForTime } -> ScoreKind.Time
        blocks.any { it.mode == Mode.Amrap } -> ScoreKind.Rounds
        else -> ScoreKind.Reps
    }

/** Tiempo de los bloques For Time de una sesión terminada. */
fun Session.timeScore() = Score(
    kind = ScoreKind.Time,
    timeMs = marks.values.sum(),
    completed = marks.all { (block, ms) ->
        val cap = workout.blocks[block].workSec
        cap == 0 || ms < cap * 1000L
    },
)

/** Mejor resultado de cada WOD. En caso de empate vale el más antiguo. */
fun List<Result>.bests(): List<Result> = sortedBy { it.id }
    .filter { it.markKey != null && !it.score.isEmpty }
    .groupBy { it.markKey }
    .map { (_, same) -> same.reduce { best, r -> if (r.score.beats(best.score)) r else best } }
    .sortedBy { it.name.lowercase() }

/** Historial guardado en el dispositivo, del más reciente al más antiguo. */
class ResultStore(
    private val load: (String) -> String? = ::loadPref,
    private val save: (String, String) -> Boolean = ::savePref,
) {
    var results by mutableStateOf(read())
        private set

    private fun read(): List<Result> {
        val text = load(KEY) ?: return emptyList()
        return try {
            json.decodeFromString(text)
        } catch (_: IllegalArgumentException) {
            // Si no se puede leer, se aparta una copia en vez de perderlo al guardar encima.
            save("$KEY-ilegible", text)
            emptyList()
        }
    }

    fun add(result: Result) = update((results + result).sortedByDescending { it.id })
    fun remove(id: Long) = update(results.filter { it.id != id })

    private fun update(updated: List<Result>): Boolean {
        if (!save(KEY, json.encodeToString(updated))) return false
        results = updated
        return true
    }

    private companion object {
        const val KEY = "results"
        val json = Json { ignoreUnknownKeys = true }
    }
}
