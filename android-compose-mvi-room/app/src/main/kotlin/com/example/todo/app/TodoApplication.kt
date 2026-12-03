package com.example.todo.app

import android.app.Application

/** Holds the one [AppContainer] of the process, so every screen shares the same database and repository. */
class TodoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // The server address comes from the build (-PtodoServerUrl=…); see app/build.gradle.kts.
        container = AppContainer(this, BuildConfig.TODO_SERVER_URL)
    }
}
