package io.github.smellouk.littlebloom.core.domain.platform

/**
 * Asks the OS for permission to post notifications (Android 13+ `POST_NOTIFICATIONS`, iOS
 * authorization). Call from UI code in response to a user action (SCREENS.md onboarding step 5),
 * never on app start.
 */
public interface NotificationPermissionRequester {
    /** True if notifications may be posted right now (granted, or no runtime permission needed). */
    public suspend fun isGranted(): Boolean

    /**
     * Shows the system prompt if it is still needed and suspends until the user answers.
     * Returns whether notifications may be posted afterwards. If no screen is available to show
     * the prompt, returns the current state without prompting.
     */
    public suspend fun request(): Boolean
}
