package com.nova.aiassistant

import com.nova.aiassistant.study.StudyStreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyStreakCalculatorTest {
    @Test
    fun consecutiveDayIncrementsStreak() {
        assertEquals(6, StudyStreakCalculator.nextStreak(5, "2027-01-01", "2027-01-02"))
    }

    @Test
    fun missedDayResetsStreak() {
        assertEquals(1, StudyStreakCalculator.nextStreak(12, "2026-12-30", "2027-01-02"))
    }

    @Test
    fun completingTwiceOnSameDayDoesNotIncrementAgain() {
        assertEquals(5, StudyStreakCalculator.nextStreak(5, "2027-01-02", "2027-01-02"))
    }

    @Test
    fun firstCompletionStartsAtOne() {
        assertEquals(1, StudyStreakCalculator.nextStreak(0, "", "2027-01-02"))
    }

    @Test
    fun invalidCurrentDateStartsFreshStreak() {
        assertEquals(1, StudyStreakCalculator.nextStreak(8, "2027-01-01", "not-a-date"))
    }
}
