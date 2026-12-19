package com.sculptflow.app

import android.app.Application
import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.RestTimerService

class SculptFlowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        RestTimerService.ensureChannels(this)
        container = AppContainer(this)
        // Parse the bundled exercise catalog off the main thread so launch stays smooth.
        val repository = container.exerciseRepository
        if (repository is ExerciseRepositoryImpl) {
            Thread({ runCatching { repository.prewarm() } }, "catalog-prewarm").start()
        }
    }
}
