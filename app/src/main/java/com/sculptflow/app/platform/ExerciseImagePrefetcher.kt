package com.sculptflow.app.platform

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.domain.model.WorkoutDayType

/**
 * Prefetches thumbnail URLs for exercises in her routines (plus top swap options) into Coil's
 * disk cache while on Wi-Fi / unmetered networks, so swapped and library lifts still show photos
 * in offline basement gyms.
 */
suspend fun prefetchExerciseImages(context: Context, urls: List<String>) {
    val loader = Coil.imageLoader(context)
    urls.asSequence()
        .map { it.trim() }
        .filter { it.startsWith("http://") || it.startsWith("https://") }
        .distinct()
        .forEach { url ->
            runCatching {
                loader.execute(
                    ImageRequest.Builder(context)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                )
            }
        }
}

fun enqueueExerciseImagePrefetch(context: Context) {
    runCatching {
        val request = OneTimeWorkRequestBuilder<ExerciseImagePrefetchWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            ExerciseImagePrefetchWorker.WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}

class ExerciseImagePrefetchWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? SculptFlowApp)?.container ?: return Result.failure()
        val repo = container.exerciseRepository
        val routineDays = listOf(
            WorkoutDayType.PULL,
            WorkoutDayType.PUSH,
            WorkoutDayType.LEGS,
            WorkoutDayType.REST_CARDIO,
            WorkoutDayType.STRETCH
        )
        val additions = runCatching { container.workoutLogRepository.getRoutineAdditionsOnce() }
            .getOrDefault(emptyList())
        val baseExercises = routineDays.flatMap { repo.getExercisesForDay(it) } +
            additions.mapNotNull { repo.getExerciseById(it.exerciseId) }
        val urls = buildList {
            baseExercises.forEach { ex ->
                if (ex.thumbnailUrl.isNotBlank()) add(ex.thumbnailUrl)
                repo.getSwapAlternatives(ex.id).take(3).forEach { swap ->
                    if (swap.thumbnailUrl.isNotBlank()) add(swap.thumbnailUrl)
                }
            }
        }
        prefetchExerciseImages(applicationContext, urls)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "dishe_exercise_image_prefetch"
    }
}
