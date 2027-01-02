package com.estebancoloradogonzalez.whitelightpassmobile.history

/** Every change of the vault, in memory. Holds secrets (EST-30). */
class History(
    val changes: List<Change>,
) {
    override fun toString() = "History(${changes.size} changes)"

    companion object {
        val EMPTY = History(emptyList())
    }
}
