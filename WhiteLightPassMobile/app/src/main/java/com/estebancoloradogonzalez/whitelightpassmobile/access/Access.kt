package com.estebancoloradogonzalez.whitelightpassmobile.access

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ContractError
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorCode
import com.estebancoloradogonzalez.whitelightpassmobile.ErrorMessages
import com.estebancoloradogonzalez.whitelightpassmobile.Result
import com.estebancoloradogonzalez.whitelightpassmobile.history.History
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceData
import com.estebancoloradogonzalez.whitelightpassmobile.storage.DeviceStorage
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.Libsodium
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.OpenedVault
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultFile
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultHeader
import com.estebancoloradogonzalez.whitelightpassmobile.vaultfile.VaultKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.UUID

/** Creates, opens and locks the vault. The only owner of the open vault and of its state (COM-03). */
class Access(
    private val storage: DeviceStorage,
    clock: Clock,
    private val libsodium: Libsodium,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val vaultFile = VaultFile(libsodium)
    private val calibration = KeyCalibration(clock, libsodium)
    private val random = SecureRandom()

    // The operations that change something wait for each other: the vault is saved whole (blueprint, 6).
    private val turn = Mutex()
    private var openVault: OpenedVault? = null

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<AccessState> = _state.asStateFlow()

    /** INT-02. Creates the only vault of the device, empty, and leaves it open. */
    suspend fun create(
        passphrase: String,
        acceptsNoRecovery: Boolean,
    ): Result<AccessState> = runInTurn { createNow(passphrase, acceptsNoRecovery) }

    /** INT-04. Opens the copy of the device. There is no limit of attempts (RF-05). */
    suspend fun unlock(passphrase: String): Result<AccessState> = runInTurn { unlockNow(passphrase) }

    /** INT-05. Forgets the key and the content of the vault. If nothing is in progress, it does not wait. */
    suspend fun lock(): Result<AccessState> =
        turn.withLock {
            if (state.value == AccessState.OPEN) {
                openVault?.close()
                openVault = null
                _state.value = AccessState.LOCKED
            }
            if (state.value == AccessState.LOCKED) {
                Result.Success(state.value)
            } else {
                Result.Failure(ErrorCode.STATE_NOT_ALLOWED)
            }
        }

    // The copy decides, so a sudden end between the two writes leaves nothing half done.
    private fun readInitialState(): AccessState {
        val hasCopy = storage.hasVaultCopy()
        return when {
            hasCopy is Result.Success && !hasCopy.value -> AccessState.NO_VAULT
            storage.readDeviceData()?.accessState == AccessState.TAMPERED_COPY -> AccessState.TAMPERED_COPY
            else -> AccessState.LOCKED
        }
    }

    private suspend fun runInTurn(operation: CoroutineScope.() -> Result<AccessState>) =
        turn.withLock { withContext(dispatcher) { operation() } }

    private fun CoroutineScope.createNow(
        passphrase: String,
        acceptsNoRecovery: Boolean,
    ): Result<AccessState> {
        rejectionOfCreate(passphrase, acceptsNoRecovery)?.let { return Result.Failure(it) }
        val salt = randomBytes(VaultKey.SALT_SIZE)
        val calibrated =
            when (val result = calibration.deriveNewKey(passphrase, salt)) {
                is Result.Failure -> return result
                is Result.Success -> result.value
            }
        val vault = newVault(calibrated, salt)
        val saved = saveNewVault(vault)
        if (saved is Result.Failure) {
            vault.close()
            return saved
        }
        return open(vault)
    }

    private fun rejectionOfCreate(
        passphrase: String,
        acceptsNoRecovery: Boolean,
    ): ContractError? =
        when {
            // RES-02: there is only one vault.
            state.value != AccessState.NO_VAULT -> {
                ContractError(ErrorCode.VAULT_ALREADY_EXISTS, emptyList())
            }

            passphrase.isEmpty() -> {
                passphraseMissing()
            }

            // REG-07: nobody can recover the vault, and the user must know it before creating it.
            !acceptsNoRecovery -> {
                ContractError(ErrorCode.MISSING_CONFIRMATION, listOf(ErrorMessages.NO_RECOVERY_WARNING))
            }

            else -> {
                null
            }
        }

    private fun newVault(
        calibrated: CalibratedKey,
        salt: ByteArray,
    ): OpenedVault {
        val header =
            VaultHeader(
                vaultId = UUID.randomUUID(),
                protectionId = UUID.randomUUID(),
                keySalt = salt,
                keyPasses = calibrated.passes,
                keyCheck = calibrated.key.keyCheck,
                nonce = randomBytes(VaultFile.NONCE_SIZE),
            )
        return OpenedVault(header, calibrated.key, History.EMPTY)
    }

    // The copy goes last: the vault exists from the moment it is saved.
    private fun saveNewVault(vault: OpenedVault): Result<Unit> {
        val previous = storage.readDeviceData()
        val savedDevice = storage.writeDeviceData(forNewVault(previous ?: DeviceData.INITIAL))
        if (savedDevice is Result.Failure) return savedDevice

        val savedCopy = storage.writeVaultCopy(vaultFile.write(vault.header, vault.key, vault.history))
        if (savedCopy is Result.Failure) {
            // If this fails too, nothing is lost: without a copy, the state is NO_VAULT anyway.
            if (previous == null) storage.deleteDeviceData() else storage.writeDeviceData(previous)
        }
        return savedCopy
    }

    // What was known of another vault is not valid for this one (domain model, 2.5). The settings stay.
    private fun forNewVault(data: DeviceData) =
        data.copy(
            accessState = AccessState.LOCKED,
            confirmedProtectionId = null,
            confirmedProtectionNumber = null,
            unadoptedProtectionNumber = null,
            pendingChangeIds = emptyList(),
        )

    private fun CoroutineScope.unlockNow(passphrase: String): Result<AccessState> {
        if (state.value == AccessState.OPEN) return Result.Success(state.value)
        rejectionOfUnlock(passphrase)?.let { return Result.Failure(it) }
        val copy =
            when (val result = storage.readVaultCopy()) {
                is Result.Failure -> return result
                is Result.Success -> result.value
            }
        return when (val opened = vaultFile.open(copy, passphrase)) {
            is Result.Success -> {
                open(opened.value)
            }

            is Result.Failure -> {
                if (opened.error.code == ErrorCode.TAMPERED_COPY) markAsTampered()
                opened
            }
        }
    }

    private fun rejectionOfUnlock(passphrase: String): ContractError? =
        when {
            state.value == AccessState.TAMPERED_COPY -> ContractError(ErrorCode.TAMPERED_COPY, emptyList())
            state.value != AccessState.LOCKED -> ContractError(ErrorCode.STATE_NOT_ALLOWED, emptyList())
            passphrase.isEmpty() -> passphraseMissing()
            else -> null
        }

    // Whoever asked may have left while the key was calculated. Then nobody is waiting for an open vault (CA-04).
    private fun CoroutineScope.open(vault: OpenedVault): Result<AccessState> {
        if (isActive) {
            openVault = vault
            _state.value = AccessState.OPEN
        } else {
            vault.close()
            _state.value = AccessState.LOCKED
        }
        return Result.Success(state.value)
    }

    private fun markAsTampered() {
        // Saved before it is shown, so a sudden end in between does not ask for the passphrase again.
        // If it cannot be saved, the next attempt after a restart finds it out again.
        val data = storage.readDeviceData() ?: DeviceData.INITIAL
        storage.writeDeviceData(data.copy(accessState = AccessState.TAMPERED_COPY))
        _state.value = AccessState.TAMPERED_COPY
    }

    private fun passphraseMissing() = ContractError(ErrorCode.INVALID_DATA, listOf(ErrorMessages.PASSPHRASE_MISSING))

    private fun randomBytes(size: Int) = ByteArray(size).also(random::nextBytes)
}
