package com.dabestthebest.scrollstop

internal enum class SetupStep {
    WELCOME, RESTRICTED, ACCESSIBILITY, LIMITS, DONE;

    fun onReturn(accessibilityEnabled: Boolean, returnedFromAppInfo: Boolean): SetupStep = when {
        (this == RESTRICTED || this == ACCESSIBILITY) && accessibilityEnabled -> LIMITS
        this == RESTRICTED && returnedFromAppInfo -> ACCESSIBILITY
        else -> this
    }

    companion object {
        fun steps(hasRestrictedSettings: Boolean) = entries.filter { hasRestrictedSettings || it != RESTRICTED }

        fun afterWelcome(hasRestrictedSettings: Boolean, accessibilityEnabled: Boolean) = when {
            accessibilityEnabled -> LIMITS
            hasRestrictedSettings -> RESTRICTED
            else -> ACCESSIBILITY
        }
    }
}

internal fun SetupStep?.canReturnToDashboard(setupComplete: Boolean) = this != null && setupComplete
