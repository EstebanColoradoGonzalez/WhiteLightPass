package com.estebancoloradogonzalez.whitelightpassmobile.history

import java.util.UUID

/** Something that happened to a credential or a group. Holds secrets (EST-30). */
data class Change(
    val id: UUID,
    val type: ChangeType,
    val credentialId: UUID?,
    val groupId: UUID?,
    val timestamp: Long,
    val previousChangeIds: List<UUID>,
    val values: List<FieldValue>,
    val erasedValues: List<ErasedValue>,
) {
    override fun toString() = "Change($id, $type)"
}

/** A value set by a change. Holds a secret (EST-30). */
data class FieldValue(
    val field: Field,
    val content: String,
) {
    override fun toString() = "FieldValue($field)"
}

/** A previous value that a change removed for ever. */
data class ErasedValue(
    val changeId: UUID,
    val field: Field,
)
