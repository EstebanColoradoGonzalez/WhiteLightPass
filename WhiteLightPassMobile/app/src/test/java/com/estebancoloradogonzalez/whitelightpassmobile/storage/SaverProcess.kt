package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.value
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.TestVault
import java.io.File

/** What the process that gets killed runs: saves new vaults without stopping, and tells each one. */
object SaverProcess {
    @JvmStatic
    fun main(arguments: Array<String>) {
        val folder = File(arguments.single())
        val copy = TestVault.copy()
        generateSequence(0) { it + 1 }.forEach {
            val device = File(folder, "%06d".format(it))
            val storage = FileDeviceStorage(device)
            storage.writeDeviceData(DeviceData.INITIAL.copy(accessState = AccessState.LOCKED)).value()
            storage.writeVaultCopy(copy).value()
            confirmationOf(device).writeBytes(ByteArray(0))
            System.out.write(1)
            System.out.flush()
        }
    }

    fun confirmationOf(device: File) = File(device.path + ".confirmed")
}
