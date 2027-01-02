package com.estebancoloradogonzalez.whitelightpassmobile.composition

import com.estebancoloradogonzalez.whitelightpassmobile.access.Access
import com.estebancoloradogonzalez.whitelightpassmobile.access.MonotonicClock
import com.estebancoloradogonzalez.whitelightpassmobile.device.Device
import com.estebancoloradogonzalez.whitelightpassmobile.storage.FileDeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.Libsodium
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Creates the components and connects them. The only place that knows them all. */
class AppComposition(
    folder: File,
) {
    private val storage = FileDeviceStorage(folder)

    // Lives as long as the process: locking must finish even if the screen that asked for it is gone.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val access = Access(storage, MonotonicClock, Libsodium.forAndroid())
    val device = Device(access, storage)

    /** Locks the vault, if it is open. Called from the main thread, it has finished when it returns. */
    fun lock() {
        scope.launch { access.lock() }
    }
}
