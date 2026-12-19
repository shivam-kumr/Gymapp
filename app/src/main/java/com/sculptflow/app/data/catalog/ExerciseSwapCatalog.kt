package com.sculptflow.app.data.catalog

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType

/**
 * Extra gym-friendly swap exercises backed exclusively by verified offline asset folders
 * in app/src/main/assets/exercises/. Paired with [swapIdsByExerciseId] so busy machines
 * can be swapped with 1 tap for "Today Only".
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
            assetFolder = "Side_Lateral_Raise",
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
            assetFolder = "Incline_Dumbbell_Press",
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

    val swapIdsByExerciseId: Map<String, List<String>> = mapOf(
        // Pull Day
        "pull_lat_pulldown" to listOf("pull_v_grip_pulldown", "swap_assisted_pullups"),
        "pull_single_arm_db_row" to listOf("pull_seated_row", "pull_v_grip_pulldown"),
        "pull_v_grip_pulldown" to listOf("pull_lat_pulldown", "swap_assisted_pullups"),
        "pull_seated_row" to listOf("pull_single_arm_db_row", "pull_lat_pulldown"),
        "pull_reverse_pec_deck" to listOf("swap_bent_over_rear_delt", "push_db_side_raises"),
        "pull_bicep_hammer_alt" to listOf("swap_standard_db_bicep_curl"),
        "pull_back_extensions" to listOf("swap_floor_superman"),

        // Push Day
        "push_db_shoulder_press" to listOf("push_db_side_raises", "swap_flat_db_press_alt"),
        "push_incline_flat_press" to listOf("swap_flat_db_press_alt", "push_pec_dec_butterfly"),
        "push_db_side_raises" to listOf("pull_reverse_pec_deck", "push_db_shoulder_press"),
        "push_pec_dec_butterfly" to listOf("swap_flat_db_press_alt", "push_incline_flat_press"),
        "push_triceps_pushdown" to listOf("push_single_arm_overhead_ext"),
        "push_single_arm_overhead_ext" to listOf("push_triceps_pushdown"),

        // Legs & Peach
        "legs_bodyweight_squats" to listOf("peach_b_reverse_lunges", "legs_leg_press"),
        "legs_hamstring_curls" to listOf("peach_b_prone_leg_curl", "legs_glute_bridges"),
        "legs_leg_press" to listOf("legs_bodyweight_squats", "peach_b_reverse_lunges", "legs_leg_extensions"),
        "legs_leg_extensions" to listOf("legs_bodyweight_squats", "peach_b_reverse_lunges"),
        "legs_glute_bridges" to listOf("peach_b_vsquat_good_mornings", "peach_a_deficit_rdl"),
        "legs_abductors_adductors" to listOf("swap_seated_adductors", "legs_glute_bridges"),
        "legs_calf_raises" to listOf("cardio_elliptical_stairmaster"),

        // Peach legacy & unified
        "peach_a_tempo_leg_curl" to listOf("peach_b_prone_leg_curl", "legs_hamstring_curls"),
        "peach_a_deficit_rdl" to listOf("peach_b_paused_stiff_dl", "peach_b_vsquat_good_mornings"),
        "peach_a_hyper_ss_abductors" to listOf("swap_floor_superman", "swap_seated_adductors"),
        "peach_a_split_stance_rdl" to listOf("peach_b_paused_stiff_dl", "peach_a_deficit_rdl"),
        "peach_a_barbell_glute_bridge" to listOf("legs_glute_bridges", "peach_b_vsquat_good_mornings"),
        "peach_b_prone_leg_curl" to listOf("legs_hamstring_curls", "peach_a_tempo_leg_curl"),
        "peach_b_paused_stiff_dl" to listOf("peach_a_deficit_rdl", "peach_a_split_stance_rdl"),
        "peach_b_vsquat_good_mornings" to listOf("peach_a_barbell_glute_bridge", "peach_b_paused_stiff_dl"),
        "peach_b_standing_single_curl" to listOf("legs_hamstring_curls", "peach_b_prone_leg_curl"),
        "peach_b_abductors_drop" to listOf("swap_seated_adductors", "legs_glute_bridges"),
        "peach_b_reverse_lunges" to listOf("legs_bodyweight_squats", "legs_leg_press"),

        // Cardio
        "cardio_incline_walk" to listOf("cardio_elliptical_stairmaster", "cardio_bodyweight_hiit"),
        "cardio_elliptical_stairmaster" to listOf("cardio_incline_walk", "cardio_bodyweight_hiit"),
        "cardio_bodyweight_hiit" to listOf("cardio_incline_walk", "cardio_elliptical_stairmaster")
    )
}
