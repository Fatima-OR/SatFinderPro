package com.example.satfinderpro

import android.app.Application
import com.example.satfinderpro.data.AppDatabase

/**
 * Application class principale de SatFinderPro
 * Initialise les composants globaux de l'application
 */
class SatFinderApplication : Application() {

    /**
     * Instance de la base de données accessible globalement
     */
    val database by lazy { AppDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: SatFinderApplication
            private set
    }
}
