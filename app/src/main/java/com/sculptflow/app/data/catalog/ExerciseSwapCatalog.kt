package com.sculptflow.app.data.catalog

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType

/**
 * Extra gym-friendly swap exercises, with an offline asset folder where one shows the right
 * movement and the catalog's picture where none does. Paired with [swapIdsByExerciseId] so busy
 * machines can be swapped with 1 tap for "Today Only".
 */
object ExerciseSwapCatalog {

    val extraSwapExercises: List<Exercise> = listOf(
        Exercise(
            id = "swap_assisted_pullups",
            name = "Assisted Pull-Ups (Band / Machine)",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 sets × 8–12 reps",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "60–90 sec",
            defaultRestSeconds = 90,
            guidance = "Great machine-free swap when the lat pulldown station is occupied. Drive elbows down toward hips.",
            formCues = listOf(
                "Use a resistance band or assisted pull-up counterweight",
                "Depress shoulder blades first before bending elbows",
                "Control a 2-second lowering phase"
            ),
            assetFolder = "Pullups",
            youtubeUrl = "https://www.youtube.com/watch?v=eGo4IYlbE5g",
            youtubeAuthor = "Calisthenicmovement",
            defaultSets = 3,
            defaultReps = 10,
            orderIndex = 90
        ),
        Exercise(
            id = "swap_floor_superman",
            name = "Floor Superman Back Extensions",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 sets × 12–15 reps",
            isMustPerform = false,
            methodology = SetMethodology.TEMPO,
            restPeriodLabel = "60 sec",
            defaultRestSeconds = 60,
            guidance = "Zero-equipment alternative when the hyperextension bench is taken.",
            formCues = listOf(
                "Lie face down on a mat with arms extended overhead",
                "Lift chest and thighs together squeezing glutes and lower back",
                "Pause 1–2 seconds at the top without jerking your neck"
            ),
            assetFolder = "Superman",
            youtubeUrl = "https://www.youtube.com/watch?v=z6PJMT2y8GQ",
            youtubeAuthor = "Well+Good",
            defaultSets = 3,
            defaultReps = 12,
            orderIndex = 91
        ),
        Exercise(
            id = "swap_standard_db_bicep_curl",
            name = "Supinated Dumbbell Bicep Curls",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BICEPS,
            setsAndReps = "3 sets × 12–15 reps",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "60 sec",
            defaultRestSeconds = 60,
            guidance = "Clean alternative using light dumbbells anywhere on the floor.",
            formCues = listOf(
                "Keep elbows tucked gently beside your ribs",
                "Rotate palms up as you curl without swinging torso",
                "Lower all the way down with control"
            ),
            assetFolder = "Dumbbell_Bicep_Curl",
            youtubeUrl = "https://www.youtube.com/watch?v=ykJmrZ5v0Oo",
            youtubeAuthor = "ScottHermanFitness",
            defaultSets = 3,
            defaultReps = 12,
            orderIndex = 92
        ),
        Exercise(
            id = "swap_bent_over_rear_delt",
            name = "Dumbbell Rear-Delt Flyes",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.SHOULDERS,
            setsAndReps = "3 sets × 15 reps",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "60 sec",
            defaultRestSeconds = 60,
            guidance = "Easy dumbbell replacement when the Reverse Pec Deck machine is busy.",
            formCues = listOf(
                "Hinge hips back ~45 degrees with flat back",
                "Raise light dumbbells outward leading with pinkies slightly",
                "Avoid shrugging traps toward ears"
            ),
            assetFolder = "",
            thumbnailUrl = "https://img.youtube.com/vi/5sEjOb5ba_o/0.jpg",
            youtubeUrl = "https://www.youtube.com/watch?v=EA7u4Q_8HQ0",
            youtubeAuthor = "Jeremy Ethier",
            defaultSets = 3,
            defaultReps = 15,
            orderIndex = 93
        ),
        Exercise(
            id = "swap_flat_db_press_alt",
            name = "Flat Bench Dumbbell Press",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.CHEST,
            setsAndReps = "3–4 sets × 10–12 reps",
            isMustPerform = false,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "90 sec",
            defaultRestSeconds = 90,
            guidance = "Swap for incline/barbell press when racks or adjustable benches are full.",
            formCues = listOf(
                "Angle elbows ~45 degrees from your ribcage",
                "Touch weights lightly at mid-chest level",
                "Press smoothly up without locking out harshly"
            ),
            assetFolder = "",
            thumbnailUrl = "https://img.youtube.com/vi/RUbcymdwWsA/0.jpg",
            youtubeUrl = "https://www.youtube.com/watch?v=8fXfwG4ftaQ",
            youtubeAuthor = "Renaissance Periodization",
            defaultSets = 3,
            defaultReps = 12,
            orderIndex = 94
        ),
        Exercise(
            id = "swap_seated_adductors",
            name = "Inner-Thigh Adductor Machine",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 sets × 15 reps",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "60 sec",
            defaultRestSeconds = 60,
            guidance = "Swap when the outer abductor setup is busy or for inner-thigh focus.",
            formCues = listOf(
                "Keep lower back pressed softly into the backrest",
                "Squeeze pads together smoothly with 1-sec pause",
                "Avoid letting weight stack slam back open"
            ),
            assetFolder = "Thigh_Adductor",
            youtubeUrl = "https://www.youtube.com/watch?v=tu4o4quPv2k",
            youtubeAuthor = "PureGym",
            defaultSets = 3,
            defaultReps = 15,
            orderIndex = 95
        )
    )

    /**
     * Hand-picked stand-ins, best first: the same movement at a different station. None of them is
     * in the same day's plan (those are dropped from the sheet anyway), so all of them count.
     */
    val swapIdsByExerciseId: Map<String, List<String>> = mapOf(
        // Push Day
        "push_db_shoulder_press" to listOf(
            "fittr_25", // Lever Parallel Grip Shoulder Press
            "fittr_349", // Smith machine seated overhead barbell press
            "fittr_207", // Dumbbell Arnold Press (Seated)
            "fittr_107", // Cable Standing Shoulder Press
        ),
        "push_incline_flat_press" to listOf(
            "fittr_2501", // Machine Chest Press
            "fittr_344", // Smith machine Incline barbell bench press
            "fittr_36129", // Isolateral Incline Chest Press
            "swap_flat_db_press_alt", // Flat Bench Dumbbell Press
            "fittr_90", // Cable Bench Press
        ),
        "push_db_side_raises" to listOf(
            "fittr_86", // Cable One Arm Lateral Raise
            "fittr_37520", // Machine Lateral Raise
            "fittr_197", // Dumbbell Lateral Raise (Seated)
        ),
        "push_pec_dec_butterfly" to listOf(
            "fittr_33545", // Cable Crossover
            "fittr_14168", // Dumbbell Fly - Flat
            "fittr_72", // Cable Seated Fly
            "fittr_2919", // DB floor chest fly
        ),
        "push_triceps_pushdown" to listOf(
            "fittr_190", // Dumbbell Skull Crushers
            "fittr_18", // Standing Dumbbell Tricep Kickback
            "fittr_19", // Bench Dip
            "fittr_2", // Cable Pushdown with Rope Attachment
        ),
        "push_single_arm_overhead_ext" to listOf(
            "fittr_257", // Cable Overhead Tricep Extension With Rope
            "fittr_222", // Dumbbell Overhead Tricep Extension (Seated)
            "fittr_190", // Dumbbell Skull Crushers
            "fittr_18", // Standing Dumbbell Tricep Kickback
        ),

        // Pull Day
        "pull_lat_pulldown" to listOf(
            "swap_assisted_pullups", // Assisted Pull-Ups (Band / Machine)
            "fittr_111", // Cable One Arm Pulldown
            "fittr_33092", // Rope Pullover
            "fittr_108", // Self Assisted Pull Up
        ),
        "pull_v_grip_pulldown" to listOf(
            "fittr_111", // Cable One Arm Pulldown
            "swap_assisted_pullups", // Assisted Pull-Ups (Band / Machine)
            "fittr_33092", // Rope Pullover
            "fittr_108", // Self Assisted Pull Up
        ),
        "pull_single_arm_db_row" to listOf(
            "fittr_5392", // Unilateral Machine Rows
            "fittr_384", // Unilateral seated cable pulls
            "fittr_224", // Dumbbell Bent Over Rows
            "fittr_4436", // T Bar Rows
        ),
        "pull_seated_row" to listOf(
            "fittr_38745", // Low row technogym
            "fittr_224", // Dumbbell Bent Over Rows
            "fittr_5392", // Unilateral Machine Rows
            "fittr_4436", // T Bar Rows
        ),
        "pull_reverse_pec_deck" to listOf(
            "fittr_1767", // Cable Face Pull
            "swap_bent_over_rear_delt", // Dumbbell Rear-Delt Flyes
            "fittr_80", // Cable Reverse Fly
        ),
        "pull_bicep_hammer_alt" to listOf(
            "fittr_32120", // Cable Hammer Curl
            "fittr_11", // Lever Preacher Curl
            "swap_standard_db_bicep_curl", // Supinated Dumbbell Bicep Curls
            "fittr_11526", // z bar bicep curl
        ),
        "pull_back_extensions" to listOf(
            "swap_floor_superman", // Floor Superman Back Extensions
            "fittr_3358", // Cable pull through
            "fittr_322", // Seated Good Morning
            "fittr_275", // Dumbbell hyper extensions
        ),

        // Legs & Peach
        "legs_bodyweight_squats" to listOf(
            "fittr_185", // Dumbbell Goblet Squats
            "fittr_1105", // Bodyweight Box Squats
            "fittr_176", // Bodyweight Sumo Squats
        ),
        "legs_leg_press" to listOf(
            "fittr_293", // Lever Squats
            "fittr_185", // Dumbbell Goblet Squats
            "fittr_347", // Smith machine narrow squats
            "fittr_42939", // Pendulum Squats
            "fittr_120", // Barbell Hack Squat
        ),
        "legs_leg_extensions" to listOf(
            "fittr_36814", // Cable leg extension
            "fittr_6877", // Dumbbells leg extension
            "fittr_4994", // Resistance band leg extension
        ),
        "legs_abductors_adductors" to listOf(
            "swap_seated_adductors", // Inner-Thigh Adductor Machine
            "fittr_17393", // Side Lying Hip Abduction
            "fittr_7386", // Lateral Leg Raises: Abduction
            "fittr_8324", // Side lying Clam
        ),
        "legs_calf_raises" to listOf(
            "fittr_325", // Seated Machine Calf Raises
            "fittr_218", // Dumbbell Calf Raise
            "fittr_318", // Seated Calf presses
            "fittr_359", // Standing cable calf raises (Bilateral support)
        ),
        "legs_hamstring_curls" to listOf(
            "fittr_30697", // Standing cable hamstring curl
            "fittr_3198", // Dumbbell Lying Leg Curl
            "fittr_30997", // Standing leg curl machine
            "fittr_298", // Lying Unilateral Leg curls
        ),
        "legs_glute_bridges" to listOf(
            "fittr_31171", // Hip Thrust Machine
            "fittr_158", // Dumbbell Bridges
            "fittr_6010", // Weighted floor Hip thrust
            "fittr_214", // Single Leg Bridge
        ),
        "peach_a_tempo_leg_curl" to listOf(
            "fittr_30697", // Standing cable hamstring curl
            "fittr_3198", // Dumbbell Lying Leg Curl
            "fittr_40037", // Resistance band seated leg curl
            "fittr_298", // Lying Unilateral Leg curls
        ),
        "peach_a_deficit_rdl" to listOf(
            "fittr_352", // Smith machine stiff leg deadlifts
            "fittr_17392", // Kettlebell Romanian Deadlift
            "fittr_375", // Stiff leg Cable deadlifts
            "fittr_17576", // The Romanian Deadlift
        ),
        "peach_a_hyper_ss_abductors" to listOf(
            "fittr_3358", // Cable pull through
            "swap_floor_superman", // Floor Superman Back Extensions
            "fittr_361", // Standing cable hip extensors
        ),
        "peach_a_split_stance_rdl" to listOf(
            "fittr_186", // Dumbbell One Leg Stiff Deadlift
            "fittr_17392", // Kettlebell Romanian Deadlift
            "fittr_375", // Stiff leg Cable deadlifts
        ),
        "peach_a_barbell_glute_bridge" to listOf(
            "fittr_31171", // Hip Thrust Machine
            "fittr_158", // Dumbbell Bridges
            "fittr_6010", // Weighted floor Hip thrust
            "fittr_214", // Single Leg Bridge
        ),
        "peach_b_prone_leg_curl" to listOf(
            "fittr_30697", // Standing cable hamstring curl
            "fittr_3198", // Dumbbell Lying Leg Curl
            "fittr_1736", // Leg Curl Machine
            "fittr_30997", // Standing leg curl machine
        ),
        "peach_b_paused_stiff_dl" to listOf(
            "fittr_17392", // Kettlebell Romanian Deadlift
            "fittr_375", // Stiff leg Cable deadlifts
            "fittr_352", // Smith machine stiff leg deadlifts
            "fittr_5493", // Barbell Stiff Leg Deadlift
        ),
        "peach_b_vsquat_good_mornings" to listOf(
            "fittr_47", // Smith Bent Knee Good-morning
            "fittr_322", // Seated Good Morning
            "fittr_3358", // Cable pull through
        ),
        "peach_b_standing_single_curl" to listOf(
            "fittr_30697", // Standing cable hamstring curl
            "fittr_298", // Lying Unilateral Leg curls
            "fittr_3198", // Dumbbell Lying Leg Curl
        ),
        "peach_b_abductors_drop" to listOf(
            "swap_seated_adductors", // Inner-Thigh Adductor Machine
            "fittr_17393", // Side Lying Hip Abduction
            "fittr_7386", // Lateral Leg Raises: Abduction
            "fittr_8324", // Side lying Clam
        ),
        "peach_b_reverse_lunges" to listOf(
            "fittr_195", // Dumbbell Step Ups
            "fittr_17453", // Bulgerian Split squats
            "fittr_346", // Smith machine Lunges
            "fittr_258", // Cable Reverse Lunges
        ),

        // Cardio
        "cardio_incline_walk" to listOf(
            "cardio_elliptical_stairmaster", // Elliptical / Stairmaster
            "cardio_bodyweight_hiit", // Bodyweight HIIT Finisher
        ),
        "cardio_elliptical_stairmaster" to listOf(
            "cardio_incline_walk", // Incline Treadmill Walking
            "cardio_bodyweight_hiit", // Bodyweight HIIT Finisher
        ),
        "cardio_bodyweight_hiit" to listOf(
            "cardio_incline_walk", // Incline Treadmill Walking
            "cardio_elliptical_stairmaster", // Elliptical / Stairmaster
        ),
    )
}
