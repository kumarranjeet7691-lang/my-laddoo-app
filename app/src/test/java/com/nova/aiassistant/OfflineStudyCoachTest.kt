package com.nova.aiassistant

import com.nova.aiassistant.ai.OfflineStudyCoach
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineStudyCoachTest {
    @Test
    fun broadStudyPromptProvidesUsefulOfflineGuidance() {
        val response = OfflineStudyCoach.responseFor("study related bta kuch", "SSC CGL 2027")

        assertNotNull(response)
        assertTrue(response!!.contains("SSC CGL 2027"))
        assertTrue(response.contains("practice questions"))
        assertTrue(response.contains("offline guidance"))
    }

    @Test
    fun nonStudyPromptDoesNotGetStudyTemplate() {
        assertNull(OfflineStudyCoach.responseFor("hello kya haal hai", "SSC CGL"))
    }

    @Test
    fun blankExamNameUsesSafeFallback() {
        val response = OfflineStudyCoach.responseFor("study plan batao", "")

        assertNotNull(response)
        assertTrue(response!!.contains("your target exam"))
    }
}
