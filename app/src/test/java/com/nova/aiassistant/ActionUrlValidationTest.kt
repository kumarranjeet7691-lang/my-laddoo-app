package com.nova.aiassistant

import com.nova.aiassistant.actions.ActionExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActionUrlValidationTest {
    @Test
    fun acceptsHttpAndHttpsLinksOnly() {
        assertEquals("https://example.com/path", ActionExecutor.normalizeHttpUrl("example.com/path"))
        assertEquals("https://example.com", ActionExecutor.normalizeHttpUrl("https://example.com"))
        assertEquals("http://example.com", ActionExecutor.normalizeHttpUrl("http://example.com"))
    }

    @Test
    fun rejectsUnsafeOrMalformedLinks() {
        assertNull(ActionExecutor.normalizeHttpUrl("javascript:alert(1)"))
        assertNull(ActionExecutor.normalizeHttpUrl("file:///etc/passwd"))
        assertNull(ActionExecutor.normalizeHttpUrl("https://user:pass@example.com"))
        assertNull(ActionExecutor.normalizeHttpUrl("https://"))
        assertNull(ActionExecutor.normalizeHttpUrl(""))
    }
}
