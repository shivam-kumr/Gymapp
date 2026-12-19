package com.sculptflow.app.data.catalog

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.StretchPhase
import com.sculptflow.domain.model.TrainingTerm
import com.sculptflow.domain.model.WorkoutDayType

object StretchAndTermsSeed {

    val stretches: List<Exercise> = listOf(
        // ==================== PRE-WORKOUT: SCAPULA & HIP MOBILITY (PDF 3) ====================
        Exercise(
            id = "stretch_scapula_squeeze",
            name = "Shoulder Blade Squeeze",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_SCAPULA,
            setsAndReps = "3 × 8–12 (5s hold)",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30s rest",
            defaultRestSeconds = 30,
            guidance = "Stand upright with shoulders relaxed (not shrugged up). Squeeze your shoulder blades together and hold for 5 seconds before relaxing back to start.",
            formCues = listOf(
                "Keep shoulders down—don't shrug toward ears",
                "Hold full squeeze for 5 seconds per rep",
                "Great pre-workout activation for Pull & Push days"
            ),
            assetFolder = "Scapular_Pull-Up",
            youtubeUrl = "https://www.youtube.com/watch?v=QN1oZVMMRjE",
            youtubeAuthor = "sportsinjuryclinic.net",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.PRE_WORKOUT,
            orderIndex = 101
        ),
        Exercise(
            id = "stretch_shoulder_rolls",
            name = "Shoulder Rolls",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_SCAPULA,
            setsAndReps = "3 × 5 reps",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "15–30s",
            defaultRestSeconds = 20,
            guidance = "Stand upright with chin slightly tucked. Shrug shoulders up toward your ears, roll them up and back in full slow circles to loosen the shoulder capsule.",
            formCues = listOf(
                "Chin slightly tucked throughout",
                "Slow, deliberate big circles backward",
                "Zero rushing—feel the scapula glide"
            ),
            assetFolder = "Shoulder_Circles",
            youtubeUrl = "https://www.youtube.com/watch?v=A7kgx8gGmPA",
            youtubeAuthor = "St. Peter's Health",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.PRE_WORKOUT,
            orderIndex = 102
        ),
        Exercise(
            id = "stretch_lying_hip_rotations",
            name = "Lying Hip Rotations",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.STRETCH_HIP,
            setsAndReps = "3 × 5 / leg",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 20,
            guidance = "Lie on your back with both knees bent and cross one ankle over the opposite knee. Rotate your hip in and out while gently pressing down against the crossed knee for light resistance.",
            formCues = listOf(
                "Exact tutorial from your Stretching Guide PDF",
                "Use gentle hand pressure against crossed knee",
                "5 controlled rotations per leg × 3 sets"
            ),
            assetFolder = "Adductor_Groin",
            youtubeUrl = "https://www.youtube.com/watch?v=45IhHQP_420",
            youtubeAuthor = "keGri (PDF Reference)",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.PRE_WORKOUT,
            orderIndex = 103
        ),
        Exercise(
            id = "stretch_butterfly_hip",
            name = "Butterfly Hip Stretch",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.STRETCH_HIP,
            setsAndReps = "3 × 8 / leg",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 20,
            guidance = "Sit tall on the floor with soles of your feet pressed together and knees dropping toward the ground. Use one hand to gently press one knee down for a deep adductor/hip stretch, then switch.",
            formCues = listOf(
                "Sit tall on sit-bones—avoid slouching",
                "Gentle steady pressure—never bounce knees",
                "Essential hip opener before Legs & Peach days"
            ),
            assetFolder = "Groin_and_Back_Stretch",
            youtubeUrl = "https://www.youtube.com/watch?v=6ki_Im1jFBI",
            youtubeAuthor = "Mobility Doc",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.PRE_WORKOUT,
            orderIndex = 104
        ),

        // ==================== POST-WORKOUT: COOLDOWN & DECOMPRESSION (PDF 3) ====================
        Exercise(
            id = "stretch_dead_hangs",
            name = "Dead Hangs",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_BACK,
            setsAndReps = "3 × 30–60 secs",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30–60s",
            defaultRestSeconds = 45,
            guidance = "Hang from a pull-up bar with hands shoulder-width apart using a double overhand grip. Breathe deeply and let your spine and lats decompress for 30–60 seconds.",
            formCues = listOf(
                "Double overhand grip at shoulder width",
                "Breathe slowly into ribs to decompress spine",
                "Use a step or box if bar is high"
            ),
            assetFolder = "Pullups",
            youtubeUrl = "https://www.youtube.com/watch?v=lC1mz7GOorE",
            youtubeAuthor = "Dr. Betsy Grunch",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 201
        ),
        Exercise(
            id = "stretch_shoulder_crossbody",
            name = "Shoulder Stretch (Cross-Body)",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.STRETCH_SCAPULA,
            setsAndReps = "3 × 5 / arm (5s hold)",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 15,
            guidance = "Relax your shoulders, raise one arm to shoulder height and reach across your chest. Gently pull it closer with your opposite arm and hold 5 seconds per side.",
            formCues = listOf(
                "Keep stretched shoulder depressed—don't hike it up",
                "Pull gently above or below the elbow joint",
                "Hold 5 seconds before switching arms"
            ),
            assetFolder = "Shoulder_Stretch",
            youtubeUrl = "https://www.youtube.com/watch?v=aIq0fLi8iak",
            youtubeAuthor = "React Physical Therapy",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 202
        ),
        Exercise(
            id = "stretch_levator_scapulae",
            name = "Levator Scapulae Stretch",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.STRETCH_SCAPULA,
            setsAndReps = "3 × 10–30s / side",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 20,
            guidance = "Sit relaxed, turn your head 45° to one side and look down toward your armpit/chest. Use that same-side hand to gently guide your head further down for a neck/upper-trap stretch.",
            formCues = listOf(
                "Turn head 45° and tuck chin gently",
                "Use light fingertip pressure only—never yank",
                "Hold 10–30 seconds each side"
            ),
            assetFolder = "Side_Neck_Stretch",
            youtubeUrl = "https://www.youtube.com/watch?v=TWOaYYGec2U",
            youtubeAuthor = "Silverbush Physical Therapy",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 203
        ),
        Exercise(
            id = "stretch_knees_to_chest",
            name = "Knees to Chest Stretch",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_BACK,
            setsAndReps = "3 × 30–60s / leg",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 30,
            guidance = "Lie flat on your back with one knee bent or extended along the floor. Pull the opposite knee toward your chest holding behind the thigh or on the shinbone while lengthening your tailbone.",
            formCues = listOf(
                "Keep tailbone heavy on the mat—don't curl hips up",
                "Deep slow breaths to release lower-back tension",
                "Hold 30–60 seconds before switching legs"
            ),
            assetFolder = "One_Knee_To_Chest",
            youtubeUrl = "https://www.youtube.com/watch?v=1UVIT5G1R2k",
            youtubeAuthor = "Hospital for Special Surgery (HSS)",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 204
        ),
        Exercise(
            id = "stretch_cat_cow",
            name = "Cat-Cow Stretch",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_BACK,
            setsAndReps = "3 × 1–2 mins",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30s",
            defaultRestSeconds = 30,
            guidance = "Start on all fours. Inhale deeply as you press into hands and look up (Cow), then exhale tucking your chin to chest while arching your spine toward the ceiling (Cat). Move with every breath.",
            formCues = listOf(
                "Synchronize each arch and dip with your breath",
                "Spread fingers wide and press evenly into mat",
                "Smooth, unhurried spinal wave for 1–2 minutes"
            ),
            assetFolder = "Cat_Stretch",
            youtubeUrl = "https://www.youtube.com/watch?v=oMDrs7dPtxI",
            youtubeAuthor = "Yoga with Shvasa",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 205
        ),
        Exercise(
            id = "stretch_supermans",
            name = "Super Mans",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.STRETCH_BACK,
            setsAndReps = "3 × 10 (2s hold)",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30–45s",
            defaultRestSeconds = 30,
            guidance = "Lie face down with arms extended overhead and legs long. Lift hands and feet gently off the floor until lower back engages (belly button slightly lifted), hold 2 seconds, and lower.",
            formCues = listOf(
                "Reach long through fingers and toes rather than cramping neck",
                "Keep gaze down at the floor for neutral neck",
                "Hold top contraction 2 full seconds per rep"
            ),
            assetFolder = "Superman",
            youtubeUrl = "https://www.youtube.com/watch?v=nuKDHrBlpFs",
            youtubeAuthor = "Colossus Fitness",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 206
        ),
        Exercise(
            id = "stretch_piriformis",
            name = "Piriformis Stretch",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.STRETCH_HIP,
            setsAndReps = "3 × 5 / leg (3–5s hold)",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Continuous",
            defaultRestSeconds = 20,
            guidance = "Lie on your back and cross one leg fully over the opposite thigh. Pull the crossed knee gently across toward your opposite shoulder and hold 3–5 seconds per rep.",
            formCues = listOf(
                "Keep lower back relaxed against the floor",
                "Pull crossed knee diagonally toward opposite shoulder",
                "Hold 3–5 seconds for deep glute/piriformis release"
            ),
            assetFolder = "Piriformis-SMR",
            youtubeUrl = "https://www.youtube.com/watch?v=HCM0s7kaWYo",
            youtubeAuthor = "Dan Hellman",
            isPrePostStretch = true,
            stretchPhase = StretchPhase.POST_WORKOUT,
            orderIndex = 207
        )
    )

    val trainingTerms: List<TrainingTerm> = listOf(
        TrainingTerm(
            title = "Pyramiding",
            badge = "Pyramid",
            description = "Start working sets in your target rep range (e.g., 5–8 or 12–15) and increase weight each set so you reach muscular failure on your final set. If it feels too light, push past the rep target—you're ready to go heavier next time."
        ),
        TrainingTerm(
            title = "Super Sets (S/S)",
            badge = "S/S",
            description = "Perform 2 exercises back-to-back with minimal or zero rest in between (e.g., Hamstring Hyperextensions immediately into Seated Abductors)."
        ),
        TrainingTerm(
            title = "Drop Sets & Double Drop Sets",
            badge = "Drop / 2× Drop",
            description = "After hitting failure on your final set, immediately reduce the weight and continue to failure again. Single Drop = drop once; Double Drop = drop weight twice back-to-back."
        ),
        TrainingTerm(
            title = "Rep Out Sets",
            badge = "Rep Out",
            description = "An all-out higher-rep set performed after your heaviest pyramid sets, using lighter weight to flush the target muscle with blood."
        ),
        TrainingTerm(
            title = "Rest-Pause Sets",
            badge = "Rest-Pause",
            description = "Hit failure 3 times in quick succession with the same weight and only 15 seconds rest between mini-sets (used on Prone Leg Curls in Peach Week B)."
        ),
        TrainingTerm(
            title = "Rest Period Guide",
            badge = "Rest Timers",
            description = "• Heavy Compounds (Bench, Squat, RDL, Glute Bridge): 1–3.5 mins\n• Heavy Exercises (Shoulder Press, Rows): 1–2 mins\n• Accessories (Curls, Flyes, Pushdowns, Laterals): 45–90 secs\n• Bodyweight & Mobility: 30–90 secs"
        )
    )
}
