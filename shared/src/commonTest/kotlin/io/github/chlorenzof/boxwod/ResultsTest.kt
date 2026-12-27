package io.github.chlorenzof.boxwod

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResultsTest {
    private val amrap = Workout(listOf(Block(Mode.Amrap, 1200)))
    private val forTime = Workout(listOf(Block(Mode.ForTime, 600)), prepSec = 0)
    private fun rounds(id: Long, rounds: Int, reps: Int, name: String = "Cindy", rx: Boolean = true) =
        Result(id, name, amrap, Score(ScoreKind.Rounds, rounds = rounds, reps = reps), rx)
    private fun time(id: Long, sec: Int, completed: Boolean = true) =
        Result(id, "Fran", forTime, Score(ScoreKind.Time, timeMs = sec * 1000L, completed = completed))

    @Test
    fun bestAmrapIsMoreRoundsThenMoreReps() {
        assertEquals(listOf(2L), listOf(rounds(1, 15, 20), rounds(2, 16, 0), rounds(3, 16, 0)).bests().map { it.id })
    }

    @Test
    fun bestForTimeIsFastestAndIgnoresUnfinished() {
        assertEquals(listOf(2L), listOf(time(1, 300), time(2, 280), time(3, 600, completed = false)).bests().map { it.id })
        assertTrue(listOf(time(1, 600, completed = false)).bests().isEmpty())
    }

    @Test
    fun onlyComparableResultsShareAMark() {
        val mine = listOf(rounds(1, 10, 0), rounds(2, 20, 0, rx = false), rounds(3, 5, 0, name = " cindy "), rounds(4, 9, 0, name = ""))
        assertEquals(setOf(1L, 2L), mine.bests().map { it.id }.toSet())
        val shorter = rounds(5, 3, 0).copy(workout = Workout(listOf(Block(Mode.Amrap, 600))))
        assertEquals(3, (mine + shorter).bests().size)
    }

    @Test
    fun reachingTheCapIsNotCompleted() {
        val capped = Session(forTime).apply { tick(600_000) }
        assertFalse(capped.timeScore().completed)
        val done = Session(forTime).apply { tick(599_000); advance() }
        assertEquals(Score(ScoreKind.Time, timeMs = 599_000), done.timeScore())
    }

    @Test
    fun historySurvivesRestartAndDeletes() {
        val disk = mutableMapOf<String, String>()
        fun open() = ResultStore(disk::get) { k, v -> disk[k] = v; true }
        open().apply { add(rounds(1, 10, 0)); add(rounds(2, 11, 3).copy(note = "Piñón ñ \"ok\"")) }
        assertEquals(listOf(2L, 1L), open().results.map { it.id })
        assertEquals("Piñón ñ \"ok\"", open().results.first().note)
        open().remove(2)
        assertEquals(listOf(1L), open().results.map { it.id })
    }

    @Test
    fun unreadableHistoryIsSetAsideAndFailedSaveIsReported() {
        val disk = mutableMapOf("results" to "{roto")
        assertTrue(ResultStore(disk::get) { k, v -> disk[k] = v; true }.results.isEmpty())
        assertEquals("{roto", disk["results-ilegible"])
        val full = ResultStore({ null }) { _, _ -> false }
        assertFalse(full.add(rounds(1, 1, 1)))
        assertTrue(full.results.isEmpty())
    }
}
