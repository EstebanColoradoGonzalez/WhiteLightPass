package com.estebancoloradogonzalez.whitelightpassmobile

import java.io.File

/** Finds folders of the repository from the place where Gradle runs the tests. */
object SourceTree {
    private val repository: File =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "shared-test-cases").isDirectory }

    val main = File(repository, "WhiteLightPassMobile/app/src/main/java/com/estebancoloradogonzalez/whitelightpassmobile")

    val sharedVaultCases = File(repository, "shared-test-cases/vault-file")
}
