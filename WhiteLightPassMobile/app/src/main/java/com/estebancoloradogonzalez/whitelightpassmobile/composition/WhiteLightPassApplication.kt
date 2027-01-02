package com.estebancoloradogonzalez.whitelightpassmobile.composition

import android.app.Application

/** Keeps the components for as long as the process lives. */
class WhiteLightPassApplication : Application() {
    lateinit var composition: AppComposition
        internal set

    override fun onCreate() {
        super.onCreate()
        composition = AppComposition(noBackupFilesDir)
    }
}
