package io.github.smellouk.littlebloom.core.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [NotificationPermissionRequester] backed by the current activity's ActivityResult launcher.
 *
 * The activity owns the launcher (it must be registered before `onStart`) and plugs it in:
 * ```
 * val launcher = registerForActivityResult(RequestPermission(), requester::onPermissionResult)
 * requester.attach(launcher::launch)            // onCreate
 * requester.detach(...)                         // onDestroy
 * ```
 * Compose code then calls [request] from a UI coroutine (main thread). After a configuration
 * change the recreated activity's launcher receives the result, so a pending [request] still
 * completes.
 */
public class AndroidNotificationPermissionRequester(
    private val context: Context,
) : NotificationPermissionRequester {
    @Volatile private var launcher: ((String) -> Unit)? = null

    @Volatile private var pending: CompletableDeferred<Boolean>? = null
    private val mutex = Mutex()

    public fun attach(launch: (permission: String) -> Unit) {
        launcher = launch
    }

    public fun detach(launch: (permission: String) -> Unit) {
        if (launcher === launch) launcher = null
    }

    /** Pass the ActivityResult callback's value here. */
    public fun onPermissionResult(granted: Boolean) {
        pending?.complete(granted)
    }

    override suspend fun isGranted(): Boolean = isGrantedNow()

    override suspend fun request(): Boolean =
        mutex.withLock {
            if (isGrantedNow() || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return isGrantedNow()
            val launch = launcher ?: return false
            val result = CompletableDeferred<Boolean>()
            pending = result
            try {
                launch(Manifest.permission.POST_NOTIFICATIONS)
                result.await()
            } finally {
                pending = null
            }
            // The permission may be granted while notifications are still switched off in settings.
            isGrantedNow()
        }

    private fun isGrantedNow(): Boolean {
        val permission =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return permission && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
