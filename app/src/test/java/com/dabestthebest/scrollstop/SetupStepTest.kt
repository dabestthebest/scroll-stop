package com.dabestthebest.scrollstop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SetupStepTest {
    @Test fun androidBefore13SkipsRestrictedSettings() {
        assertFalse(SetupStep.RESTRICTED in SetupStep.steps(false))
        assertEquals(SetupStep.ACCESSIBILITY, SetupStep.afterWelcome(false, false))
    }

    @Test fun restrictedStepContinuesAfterAppInfoOrAnEnabledService() {
        assertEquals(SetupStep.RESTRICTED, SetupStep.afterWelcome(true, false))
        assertEquals(SetupStep.RESTRICTED, SetupStep.RESTRICTED.onReturn(false, false))
        assertEquals(SetupStep.ACCESSIBILITY, SetupStep.RESTRICTED.onReturn(false, true))
        assertEquals(SetupStep.LIMITS, SetupStep.RESTRICTED.onReturn(true, false))
    }

    @Test fun enablingAccessibilityAdvancesToLimits() {
        assertEquals(SetupStep.ACCESSIBILITY, SetupStep.ACCESSIBILITY.onReturn(false, true))
        assertEquals(SetupStep.LIMITS, SetupStep.ACCESSIBILITY.onReturn(true, false))
        assertEquals(SetupStep.LIMITS, SetupStep.afterWelcome(true, true))
    }
}
