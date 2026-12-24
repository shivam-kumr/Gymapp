package com.sculptflow.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.RestTimerService
import com.sculptflow.app.platform.enqueueExerciseImagePrefetch

class SculptFlowApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        RestTimerService.ensureChannels(this)
        container = AppContainer(this)
        // Re-enqueue daily backup schedule if the OS dropped it (cheap and idempotent).
        container.autoBackup.ensureScheduled()
        // Parse the bundled exercise catalog off the main thread so launch stays smooth.
        val repository = container.exerciseRepository
        if (repository is ExerciseRepositoryImpl) {
            Thread({ runCatching { repository.prewarm() } }, "catalog-prewarm").start()
        }
        // Cache routine + top-swap photos on Wi-Fi for offline gyms.
        enqueueExerciseImagePrefetch(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.20).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("exercise_images"))
                    .maxSizeBytes(250L * 1024 * 1024)
                    .build()
            }
            // Use cached copies even if server headers say expired.
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
}
