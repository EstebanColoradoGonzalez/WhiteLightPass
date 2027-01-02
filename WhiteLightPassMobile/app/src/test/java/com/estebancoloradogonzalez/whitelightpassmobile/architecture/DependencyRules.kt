package com.estebancoloradogonzalez.whitelightpassmobile.architecture

/** Says which rules of the architecture a source file breaks. Reads text only. */
object DependencyRules {
    /** The only file outside Composition that connects the system with the screens. */
    private const val MAIN_ACTIVITY = "MainActivity"
    private const val COMPOSITION = "composition"
    private const val SCREENS = "screens"

    private val logicFolders =
        setOf("device", "access", "credentials", "passwords", "delivery", "importing", "sync")

    /** "Depende de" of the blueprint, 5.1. */
    private val allowedFolders =
        mapOf(
            SCREENS to logicFolders,
            "autofill" to logicFolders + SCREENS + COMPOSITION,
            "device" to setOf("access", "delivery", "sync", "storage"),
            "access" to setOf("passwords", "cloud", "history", "vaultfile", "storage"),
            "credentials" to setOf("access", "passwords", "history"),
            "passwords" to emptySet(),
            "delivery" to setOf("credentials", "storage"),
            "importing" to setOf("credentials"),
            "sync" to setOf("access", "passwords", "cloud", "history", "vaultfile", "storage"),
            "cloud" to setOf("vaultfile", "storage"),
            "history" to emptySet(),
            "vaultfile" to setOf("history"),
            "storage" to emptySet(),
        )

    private val foldersWithoutOutsideWorld = setOf("passwords", "history", "vaultfile")
    private val foldersOfScreens = setOf(SCREENS, "autofill", COMPOSITION)
    private val foldersWithAndroid = foldersOfScreens + setOf("access", "delivery", "cloud", "storage")

    private val commentOrText = Regex("//[^\\n]*|/\\*.*?\\*/|\"\"\".*?\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*\"", RegexOption.DOT_MATCHES_ALL)
    private val folderUse = Regex("whitelightpassmobile\\.([a-z]\\w*)")
    private val network = Regex("\\b(?:java|javax|android)\\.net\\b|\\b(?:HttpURLConnection|HttpsURLConnection|okhttp3|Socket|WebView)\\b")
    private val clipboard = Regex("\\b(?:Clipboard\\w*|ClipData|LocalClipboard\\w*)\\b")
    private val disk =
        Regex("\\bjava\\.io\\b|\\bjava\\.nio\\.(?:file|channels)\\b|\\b(?:SharedPreferences|openFile(?:Output|Input)|DataStore|SQLite\\w*)\\b")
    private val clock =
        Regex("\\b(?:currentTimeMillis|nanoTime|SystemClock|TimeSource|Clock|measureTime\\w*|Calendar)\\b|\\bjava\\.time\\b|\\bDate\\(")
    private val sodium = Regex("\\bcom\\.(?:goterl|sun\\.jna)\\b")
    private val otherCryptography = Regex("\\bjavax\\.crypto\\b|\\bjava\\.security\\.(?!SecureRandom\\b)|\\bandroid\\.security\\b")
    private val insecureRandom = Regex("\\bkotlin\\.random\\b|\\bjava\\.util\\.Random\\b|\\bMath\\.random\\b|(?<![\\w.])Random\\b|\\.random\\(")
    private val output = Regex("\\bandroid\\.util\\.Log\\b|\\bLog\\.\\w|\\bprint(?:ln|StackTrace)?\\(|\\bSystem\\.(?:out|err)\\b")
    private val android = Regex("\\b(?:android|androidx)\\.")
    private val compose = Regex("\\bandroidx\\.(?:compose|activity|navigation3|lifecycle)\\b")
    private val savedState = Regex("\\b(?:rememberSaveable|SavedStateHandle|onSaveInstanceState)\\b")
    private val ownerlessTask = Regex("\\bGlobalScope\\b")

    /** Checks a file of main. [folder] is empty for the files common to all. */
    fun check(
        folder: String,
        fileName: String,
        source: String,
    ): List<String> {
        val code = commentOrText.replace(source, " ")
        val name = folder.ifEmpty { fileName }
        val isScreen = folder in foldersOfScreens || fileName == MAIN_ACTIVITY
        return folderRules(folder, fileName, code) +
            listOfNotNull(
                "EST-17: $name uses the network".takeIf { folder != "cloud" && network in code },
                "EST-17: $name uses the clipboard".takeIf { folder != "delivery" && clipboard in code },
                "EST-17: $name uses the disk".takeIf { folder != "storage" && folder != COMPOSITION && disk in code },
                "EST-18: $name uses the clock".takeIf { folder in foldersWithoutOutsideWorld && clock in code },
                "EST-19: $name uses Android".takeIf { !isScreen && folder !in foldersWithAndroid && android in code },
                "EST-19: $name uses the screens of Android".takeIf { !isScreen && compose in code },
                "EST-25: $name saves the state of a screen".takeIf { savedState in code },
                "EST-26: $name starts a task without an owner".takeIf { ownerlessTask in code },
                "EST-30: $name writes to a log or the console".takeIf { output in code },
                "EST-31: $name uses libsodium".takeIf { folder != "vaultfile" && sodium in code },
                "EST-31: $name uses cryptography outside libsodium".takeIf { otherCryptography in code },
                "EST-44: $name uses an insecure random source".takeIf { insecureRandom in code },
            )
    }

    fun isKnownFolder(folder: String) = folder.isEmpty() || folder == COMPOSITION || folder in allowedFolders

    private fun folderRules(
        folder: String,
        fileName: String,
        code: String,
    ): List<String> {
        if (folder == COMPOSITION) return emptyList()
        val allowed = if (fileName == MAIN_ACTIVITY) setOf(COMPOSITION, SCREENS) else allowedFolders[folder].orEmpty()
        return folderUse
            .findAll(code)
            .map { it.groupValues[1] }
            .filter { it != folder && it !in allowed && isKnownFolder(it) }
            .distinct()
            .map { "EST-15: ${folder.ifEmpty { fileName }} uses $it" }
            .toList()
    }

    private operator fun Regex.contains(text: String) = containsMatchIn(text)
}
