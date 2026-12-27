package io.github.chlorenzof.boxwod

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable

enum class Mode(val title: String, val hint: String) {
    Tabata("Tabata", "Trabajo y descanso por rondas"),
    Amrap("AMRAP", "Máximas rondas en un tiempo fijo"),
    Emom("EMOM", "Una serie al inicio de cada intervalo"),
    ForTime("For Time", "Termina lo antes posible"),
}

/**
 * Un bloque de entrenamiento. [workSec] significa, según el modo: trabajo (Tabata),
 * duración (AMRAP), intervalo (EMOM) o límite, con 0 = sin límite (For Time).
 */
@Serializable
data class Block(val mode: Mode, val workSec: Int, val restSec: Int = 0, val rounds: Int = 1) {
    /** Duración total en segundos, o null si no tiene límite. */
    val totalSec: Int?
        get() = when (mode) {
            Mode.Tabata -> rounds * workSec + (rounds - 1) * restSec
            Mode.Amrap -> workSec
            Mode.Emom -> rounds * workSec
            Mode.ForTime -> workSec.takeIf { it > 0 }
        }

    val summary: String
        get() = when (mode) {
            Mode.Tabata -> "$rounds rondas · ${clock(workSec)} / ${clock(restSec)}"
            Mode.Amrap -> clock(workSec)
            Mode.Emom -> "$rounds rondas · cada ${clock(workSec)}"
            Mode.ForTime -> if (workSec == 0) "Sin límite" else "Límite ${clock(workSec)}"
        }

    companion object {
        fun default(mode: Mode) = when (mode) {
            Mode.Tabata -> Block(mode, workSec = 20, restSec = 10, rounds = 8)
            Mode.Amrap -> Block(mode, workSec = 12 * 60)
            Mode.Emom -> Block(mode, workSec = 60, rounds = 10)
            Mode.ForTime -> Block(mode, workSec = 15 * 60)
        }
    }
}

@Serializable
data class Workout(val blocks: List<Block>, val prepSec: Int = 10, val betweenSec: Int = 60) {
    val totalSec: Int?
        get() = if (blocks.any { it.totalSec == null }) null
        else blocks.sumOf { it.totalSec!! } + betweenSec * (blocks.size - 1).coerceAtLeast(0)
}

enum class Phase(val label: String) { Prep("Prepárate"), Work("Trabajo"), Rest("Descanso") }

data class Segment(
    val phase: Phase,
    val mode: Mode?,
    /** null = sin límite. */
    val durationMs: Long?,
    val round: Int = 1,
    val rounds: Int = 1,
    val block: Int = 0,
)

fun Workout.segments(): List<Segment> = buildList {
    if (prepSec > 0) add(Segment(Phase.Prep, null, prepSec * 1000L))
    blocks.forEachIndexed { i, b ->
        if (i > 0 && betweenSec > 0) add(Segment(Phase.Rest, null, betweenSec * 1000L, block = i))
        for (r in 1..b.rounds) {
            val duration = if (b.workSec == 0) null else b.workSec * 1000L
            add(Segment(Phase.Work, b.mode, duration, r, b.rounds, i))
            if (b.mode == Mode.Tabata && b.restSec > 0 && r < b.rounds) {
                add(Segment(Phase.Rest, b.mode, b.restSec * 1000L, r, b.rounds, i))
            }
        }
    }
}

enum class Cue { Left30, Left10, Count, Half, Work, Rest, Finish }

/** El aviso que debe sonar cuando coinciden varios. */
fun List<Cue>.toPlay(): Cue? = find { it == Cue.Finish } ?: find { it == Cue.Half } ?: lastOrNull()

/** Avanza por los segmentos según el tiempo real transcurrido; no depende de la interfaz. */
class Session(val workout: Workout) {
    val segments = workout.segments()

    /** Momento previsto en que empieza cada segmento, sin contar la preparación. */
    private val startsMs = segments.runningFold(0L) { sum, s ->
        sum + if (s.phase == Phase.Prep) 0L else s.durationMs ?: 0L
    }
    /** Mitad del entrenamiento, o null si algún bloque no tiene límite. */
    private val halfMs = workout.totalSec?.let { it * 500L }

    var index by mutableIntStateOf(0)
        private set
    var elapsedMs by mutableLongStateOf(0L)
        private set
    /** Tiempo total sin contar la preparación. */
    var trainedMs by mutableLongStateOf(0L)
        private set
    var finished by mutableStateOf(false)
        private set
    /** Tiempo de cada bloque For Time, por número de bloque. */
    var marks by mutableStateOf(emptyMap<Int, Long>())
        private set

    val current get() = segments[index]
    val next get() = segments.getOrNull(index + 1)

    fun tick(deltaMs: Long): List<Cue> {
        val cues = mutableListOf<Cue>()
        var left = deltaMs
        while (left > 0 && !finished) {
            val before = current.durationMs?.minus(elapsedMs)
            val step = if (before == null) left else minOf(left, before)
            val position = startsMs[index] + elapsedMs
            elapsedMs += step
            if (halfMs != null && current.phase != Phase.Prep && position < halfMs && position + step >= halfMs) {
                cues += Cue.Half
            }
            if (current.phase != Phase.Prep) trainedMs += step
            left -= step
            if (before != null) {
                val after = before - step
                fun reaches(sec: Int) = before > sec * 1000L && after <= sec * 1000L
                if (reaches(30)) cues += Cue.Left30
                if (reaches(10)) cues += Cue.Left10
                for (s in 3 downTo 1) if (reaches(s)) cues += Cue.Count
                if (after == 0L) cues += advance()
            }
        }
        return cues
    }

    /** Termina el segmento actual y pasa al siguiente. */
    fun advance(): Cue {
        if (current.mode == Mode.ForTime) marks = marks + (current.block to elapsedMs)
        if (index == segments.lastIndex) {
            finished = true
            return Cue.Finish
        }
        index++
        elapsedMs = 0
        return if (current.phase == Phase.Work) Cue.Work else Cue.Rest
    }
}

fun clock(totalSec: Int): String {
    val h = totalSec / 3600
    val m = totalSec / 60 % 60
    val s = (totalSec % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

/** Paso de los botones − y +: fino en tiempos cortos y mayor en los largos. */
fun nextTime(sec: Int, up: Boolean): Int {
    val ref = if (up) sec else sec - 1
    val step = when {
        ref < 120 -> 5
        ref < 300 -> 15
        ref < 600 -> 30
        else -> 60
    }
    return if (up) (sec / step + 1) * step else (sec - 1).floorDiv(step) * step
}
