package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import java.util.UUID

/** What a copy says without the master passphrase. Its bytes are in FORMAT.md. */
class VaultHeader(
    val vaultId: UUID,
    val requiresKeyFile: Boolean = false,
    val protectionLevel: UInt = 1u,
    val protectionId: UUID,
    val protectionNumber: UInt = 1u,
    val replacedProtectionNumber: UInt = 0u,
    val keySalt: ByteArray,
    val keyPasses: Int,
    val keyCheck: ByteArray,
    val nonce: ByteArray,
    val previousFileIds: List<String> = emptyList(),
)
