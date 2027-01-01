package com.nova.aiassistant

import com.nova.aiassistant.actions.ActionIntentPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionIntentPolicyTest {
    @Test
    fun allowsOnlyTheActionTheUserActuallyRequested() {
        assertTrue(ActionIntentPolicy.isExplicitlyRequested("torch", "flashlight on karo"))
        assertTrue(ActionIntentPolicy.isExplicitlyRequested("open_app", "open YouTube"))
        assertTrue(ActionIntentPolicy.isExplicitlyRequested("alarm", "set alarm 6 am"))
        assertTrue(ActionIntentPolicy.isExplicitlyRequested("whatsapp", "WhatsApp par message bhejo"))
        assertTrue(ActionIntentPolicy.isExplicitlyRequested("add_note", "save note: buy milk"))
    }

    @Test
    fun unrelatedPromptsCannotTriggerPhoneActions() {
        assertFalse(ActionIntentPolicy.isExplicitlyRequested("torch", "study related bta kuch"))
        assertFalse(ActionIntentPolicy.isExplicitlyRequested("open_app", "what is photosynthesis"))
        assertFalse(ActionIntentPolicy.isExplicitlyRequested("whatsapp", "tell me a joke"))
        assertFalse(ActionIntentPolicy.isExplicitlyRequested("add_note", "how are you"))
    }

    @Test
    fun unknownActionTypesAreNeverAllowed() {
        assertFalse(ActionIntentPolicy.isExplicitlyRequested("install_unknown_app", "install this"))
    }
}
