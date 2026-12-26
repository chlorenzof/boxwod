package com.example.programaprueba

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkoutTest {
    @Test
    fun tabataHasNoRestAfterLastRound() {
        val segments = Workout(listOf(Block(Mode.Tabata, 20, 10, 8))).segments()
        assertEquals(1 + 8 + 7, segments.size)
        assertEquals(Phase.Work, segments.last().phase)
        assertEquals(230_000L, segments.drop(1).sumOf { it.durationMs!! })
    }

    @Test
    fun emomAcceptsIntervalsOtherThanOneMinute() {
        val segments = Workout(listOf(Block(Mode.Emom, 90, rounds = 4)), prepSec = 0).segments()
        assertEquals(List(4) { 90_000L }, segments.map { it.durationMs })
    }

    @Test
    fun mixAddsRestOnlyBetweenBlocks() {
        val mix = Workout(listOf(Block(Mode.Amrap, 300), Block(Mode.ForTime, 600)), 10, 60)
        assertEquals(listOf(Phase.Prep, Phase.Work, Phase.Rest, Phase.Work), mix.segments().map { it.phase })
        assertEquals(960, mix.totalSec)
    }

    @Test
    fun longTickCarriesOverWithoutLosingTime() {
        val s = Session(Workout(listOf(Block(Mode.Emom, 30, rounds = 3)), prepSec = 5))
        s.tick(5_000 + 30_000 + 1_250)
        assertEquals(2, s.current.round)
        assertEquals(1_250, s.elapsedMs)
        assertEquals(31_250, s.trainedMs)
    }

    @Test
    fun countdownCuesSoundOnceEach() {
        val s = Session(Workout(listOf(Block(Mode.Amrap, 10)), prepSec = 0))
        val cues = buildList { repeat(400) { addAll(s.tick(33)) } }
        assertEquals(listOf(Cue.Count, Cue.Count, Cue.Count, Cue.Finish), cues)
        assertTrue(s.finished)
    }

    @Test
    fun uncappedForTimeRunsUntilStoppedAndKeepsMark() {
        val s = Session(Workout(listOf(Block(Mode.ForTime, 0)), prepSec = 0))
        s.tick(4_000_000)
        assertFalse(s.finished)
        assertEquals(Cue.Finish, s.advance())
        assertEquals(4_000_000L, s.marks[0])
    }

    @Test
    fun timeStepsAreReversible() {
        var t = 5
        repeat(60) {
            val up = nextTime(t, true)
            assertEquals(t, nextTime(up, false))
            t = up
        }
    }
}
