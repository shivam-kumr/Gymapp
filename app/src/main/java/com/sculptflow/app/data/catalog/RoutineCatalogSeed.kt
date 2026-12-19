package com.sculptflow.app.data.catalog

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType

object RoutineCatalogSeed {

    val mainExercises: List<Exercise> = listOf(
        // ==================== DAY 1: PULL DAY ====================
        Exercise(
            id = "pull_lat_pulldown",
            name = "Lat Pulldown (Shoulder Width)",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Lock your thighs firmly under the pad, grip the bar at shoulder width, lean back slightly (10–15°), and pull down to your upper chest by driving your elbows toward your hips.",
            formCues = listOf(
                "Depress shoulder blades before bending elbows",
                "Pull elbows down toward pockets—avoid swinging torso",
                "Control the bar all the way up for a full lat stretch"
            ),
            assetFolder = "Wide-Grip_Lat_Pulldown",
            youtubeUrl = "https://www.youtube.com/watch?v=bNmvKpJSWKM",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 1
        ),
        Exercise(
            id = "pull_single_arm_db_row",
            name = "Single Arm Dumbbell Rowing",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 10",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Brace one knee and hand on a flat bench with a neutral spine. Row the dumbbell in an arc back toward your hip rather than straight up to the shoulder.",
            formCues = listOf(
                "Keep hips square and torso stable without twisting",
                "Drive elbow back toward your hip pocket",
                "Lower slowly until shoulder blade protracts slightly"
            ),
            assetFolder = "One-Arm_Dumbbell_Row",
            youtubeUrl = "https://www.youtube.com/watch?v=qN54-QNO1eQ",
            youtubeAuthor = "TylerPath",
            orderIndex = 2,
            defaultSets = 3,
            defaultReps = 10
        ),
        Exercise(
            id = "pull_v_grip_pulldown",
            name = "V-Grip Pulldown",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Attach the neutral-grip V-bar. Sit tall with a proud chest, pull the attachment down to your sternum while keeping elbows tucked tight to your sides.",
            formCues = listOf(
                "Keep wrists neutral and elbows tucked close to ribs",
                "Pause 1 second at the chest to squeeze lower lats",
                "Full overhead stretch on every rep"
            ),
            assetFolder = "V-Bar_Pulldown",
            youtubeUrl = "https://www.youtube.com/watch?v=jXRxMJhOCc0",
            youtubeAuthor = "Stan Bakh",
            orderIndex = 3
        ),
        Exercise(
            id = "pull_seated_row",
            name = "Seated Rowing",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Sit upright with a soft bend in your knees. Pull the handle smoothly to your lower ribs/navel while squeezing your shoulder blades together.",
            formCues = listOf(
                "Avoid leaning way back to heave the stack",
                "Keep shoulders down away from your ears",
                "Control the eccentric forward without rounding lower back"
            ),
            assetFolder = "Seated_Cable_Rows",
            youtubeUrl = "https://www.youtube.com/watch?v=vwHG9Jfu4sw",
            youtubeAuthor = "Max Euceda",
            orderIndex = 4
        ),
        Exercise(
            id = "pull_reverse_pec_deck",
            name = "Reverse Pec Deck (Shoulder Fly)",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.SHOULDERS,
            setsAndReps = "3 × 10",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Adjust the seat so handles align horizontally with your shoulders. Press chest into the pad and sweep arms wide in an arc to isolate rear delts.",
            formCues = listOf(
                "Keep a soft elbow bend and sweep outward, not backward",
                "Relax upper traps—avoid shrugging",
                "Control the return before plates clank"
            ),
            assetFolder = "Reverse_Machine_Flyes",
            youtubeUrl = "https://www.youtube.com/watch?v=-TKqxK7-ehc",
            youtubeAuthor = "Jeremy Sry",
            orderIndex = 5,
            defaultSets = 3,
            defaultReps = 10
        ),
        Exercise(
            id = "pull_bicep_hammer_alt",
            name = "Bicep Dumbbell Curl & Hammer Curl (Alt.)",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BICEPS,
            setsAndReps = "4 × 8 (each set)",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Alternate between a supinated dumbbell bicep curl (palms up) and a neutral-grip hammer curl (thumbs up) each set with elbows pinned at your sides.",
            formCues = listOf(
                "Pin elbows slightly in front of ribs—zero swinging",
                "Full supination on bicep curls; strict neutral grip on hammers",
                "2-second lowering phase on every rep"
            ),
            assetFolder = "Hammer_Curls",
            youtubeUrl = "https://www.youtube.com/watch?v=8H5oWMNWWeQ",
            youtubeAuthor = "Hazzytrainer",
            orderIndex = 6,
            defaultSets = 4,
            defaultReps = 8
        ),
        Exercise(
            id = "pull_back_extensions",
            name = "Back Extensions",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Set the pad just below your hip crease so you can hinge freely. Lower with a neutral spine, then squeeze glutes and lower back to rise into a straight line.",
            formCues = listOf(
                "Pad sits below hip bones so hinge happens at hips",
                "Stop at a straight torso line—never over-arch lumbar",
                "Cross arms over chest or hold plate once form is clean"
            ),
            assetFolder = "Hyperextensions_Back_Extensions",
            youtubeUrl = "https://www.youtube.com/watch?v=9XN23dIEqLE",
            youtubeAuthor = "José Meireles",
            orderIndex = 7,
            prGroupId = "group_hyperextensions"
        ),

        // ==================== DAY 2: PUSH DAY ====================
        Exercise(
            id = "push_db_shoulder_press",
            name = "Shoulder Dumbbell Press",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.SHOULDERS,
            setsAndReps = "4 × 10",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Set bench upright (75–85°). Angle elbows slightly forward (~30° scapular plane) rather than flared straight out, and press overhead without locking aggressively.",
            formCues = listOf(
                "Keep elbows slightly forward of torso (scapular plane)",
                "Brace core so lower back doesn't excessively arch",
                "Lower dumbbells until they reach ear/chin level"
            ),
            assetFolder = "Dumbbell_Shoulder_Press",
            youtubeUrl = "https://www.youtube.com/watch?v=k6tzKisR3NY",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 1,
            defaultSets = 4,
            defaultReps = 10
        ),
        Exercise(
            id = "push_incline_flat_press",
            name = "Incline / Flat Dumbbell or Barbell Press",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.CHEST,
            setsAndReps = "3 × 8",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–3.5 mins",
            defaultRestSeconds = 120,
            guidance = "Set bench at 30° incline (or flat). Retract and depress shoulder blades into the bench, lower with control to upper/mid chest, and press smoothly.",
            formCues = listOf(
                "Pack shoulder blades back & down into the bench",
                "Tuck elbows ~45° from torso to protect shoulders",
                "Pause briefly at bottom stretch before pressing"
            ),
            assetFolder = "Incline_Dumbbell_Press",
            youtubeUrl = "https://www.youtube.com/watch?v=8fXfwG4ftaQ",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 2,
            defaultSets = 3,
            defaultReps = 8
        ),
        Exercise(
            id = "push_db_side_raises",
            name = "Dumbbell Side Raises",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.SHOULDERS,
            setsAndReps = "4 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Stand tall with a slight lean forward. Raise dumbbells out to the sides slightly ahead of your body until shoulder height, leading with your elbows.",
            formCues = listOf(
                "Sweep weights out wide rather than shrugging up",
                "Keep pinkies level—no extreme pouring-water twist",
                "Control the descent to keep tension on side delts"
            ),
            assetFolder = "Side_Lateral_Raise",
            youtubeUrl = "https://www.youtube.com/watch?v=Kl3LEzQ5Zqs",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 3,
            defaultSets = 4,
            defaultReps = 12
        ),
        Exercise(
            id = "push_pec_dec_butterfly",
            name = "Pec Dec Butterfly",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.CHEST,
            setsAndReps = "3 × 12",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Adjust seat so handles align with mid-chest. Keep shoulder blades pinned to the pad and bring inner elbows together to squeeze your chest.",
            formCues = listOf(
                "Focus on bringing biceps/elbows together, not hands",
                "Keep chest proud and shoulders down",
                "Stretch smoothly back without letting shoulders roll forward"
            ),
            assetFolder = "Butterfly",
            youtubeUrl = "https://www.youtube.com/watch?v=a9vQ_hwIksU",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 4
        ),
        Exercise(
            id = "push_triceps_pushdown",
            name = "Triceps Pushdown (Straight Rod)",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.TRICEPS,
            setsAndReps = "4 × 10",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Stand close to the cable with a slight hip hinge. Lock upper arms at your sides and press the straight bar down until arms are fully extended.",
            formCues = listOf(
                "Keep elbows stationary at your sides throughout",
                "Squeeze triceps hard at full extension",
                "Let bar travel above 90° elbow bend for full stretch"
            ),
            assetFolder = "Triceps_Pushdown",
            youtubeUrl = "https://www.youtube.com/watch?v=XTkr3yXrAHc",
            youtubeAuthor = "TylerPath",
            orderIndex = 5,
            defaultSets = 4,
            defaultReps = 10
        ),
        Exercise(
            id = "push_single_arm_overhead_ext",
            name = "Single Arm DB Triceps Overhead Ext.",
            dayType = WorkoutDayType.PUSH,
            muscleGroup = MuscleGroup.TRICEPS,
            setsAndReps = "3 × 10",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Sit or stand tall with the dumbbell overhead. Lower the weight behind your head by bending only at the elbow for a deep long-head tricep stretch, then press up.",
            formCues = listOf(
                "Keep upper arm pointing near vertical, elbow tucked",
                "Get a deep stretch behind the head on every rep",
                "Start with your weaker arm and match reps"
            ),
            assetFolder = "Dumbbell_One-Arm_Triceps_Extension",
            youtubeUrl = "https://www.youtube.com/watch?v=d1pIdeEySS0",
            youtubeAuthor = "TylerPath",
            orderIndex = 6,
            defaultSets = 3,
            defaultReps = 10
        ),

        // ==================== DAY 3: LEGS DAY ====================
        Exercise(
            id = "legs_bodyweight_squats",
            name = "Bodyweight Squats",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.QUADS,
            setsAndReps = "3 × 15",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "30–90 secs",
            defaultRestSeconds = 60,
            guidance = "Feet shoulder-width apart with toes slightly turned out. Sit hips back and down until thighs are at least parallel, keeping knees tracking over toes.",
            formCues = listOf(
                "Keep weight evenly across mid-foot and heel",
                "Push knees gently outward aligned with toes",
                "Drive up through heels and brace core"
            ),
            assetFolder = "Bodyweight_Squat",
            youtubeUrl = "https://www.youtube.com/watch?v=eFEVKmp3M4g",
            youtubeAuthor = "Oliver Sjostrom",
            orderIndex = 1,
            defaultSets = 3,
            defaultReps = 15
        ),
        Exercise(
            id = "legs_hamstring_curls",
            name = "Hamstring Curls",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "4 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Align your knee joint with the machine pivot and lock the lap pad snugly. Curl the weight down forcefully, pause briefly, and control the return.",
            formCues = listOf(
                "Keep hips glued to the seat—no lifting off",
                "Dorsiflex ankles (pull toes slightly toward shins)",
                "Slow 2–3 second eccentric back to full extension"
            ),
            assetFolder = "Seated_Leg_Curl",
            youtubeUrl = "https://www.youtube.com/watch?v=xdbEG3xGLI8",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 2,
            prGroupId = "group_seated_leg_curl",
            defaultSets = 4,
            defaultReps = 12
        ),
        Exercise(
            id = "legs_leg_press",
            name = "Leg Press",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.QUADS,
            setsAndReps = "4 × 15",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–3.5 mins",
            defaultRestSeconds = 120,
            guidance = "Place feet shoulder-width on the sled, lower your knees deep toward your chest without your tailbone curling off the pad, then press smoothly without snapping knees.",
            formCues = listOf(
                "Lower back and glutes stay flat against the seat pad",
                "Do not fully lock out knees at the top",
                "Higher foot placement biases glutes/hams; lower biases quads"
            ),
            assetFolder = "Leg_Press",
            youtubeUrl = "https://www.youtube.com/watch?v=EotSw18oR9w",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 3,
            defaultSets = 4,
            defaultReps = 15
        ),
        Exercise(
            id = "legs_leg_extensions",
            name = "Leg Extensions",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.QUADS,
            setsAndReps = "4 × 15",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Align knees with the machine pivot and grip the side handles firmly. Extend knees to full contraction, hold 1 second at the top, and lower under control.",
            formCues = listOf(
                "Pull yourself down into the seat using side handles",
                "Squeeze quads for 1 full second at peak extension",
                "Control the weight all the way back down"
            ),
            assetFolder = "Leg_Extensions",
            youtubeUrl = "https://www.youtube.com/watch?v=uM86QE59Tgc",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 4,
            defaultSets = 4,
            defaultReps = 15
        ),
        Exercise(
            id = "legs_glute_bridges",
            name = "Glute Bridges / Glute Circuit",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Lie flat with knees bent and shins vertical at the top. Tuck pelvis slightly, drive through your heels, and hold a hard glute squeeze at lockout.",
            formCues = listOf(
                "Keep chin tucked and ribs down—avoid lumbar hyperextension",
                "Shins vertical at the top so glutes take the load",
                "Hold peak contraction 1–2 seconds every rep"
            ),
            assetFolder = "Barbell_Glute_Bridge",
            youtubeUrl = "https://www.youtube.com/watch?v=W86oVlnLqY4",
            youtubeAuthor = "Gerardi Performance",
            orderIndex = 5,
            prGroupId = "group_glute_bridge"
        ),
        Exercise(
            id = "legs_abductors_adductors",
            name = "Abductors and Adductors",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 12 (each)",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Perform 3 sets of 12 on both Hip Abduction (pushing knees outward for upper/outer glutes) and Hip Adduction (squeezing knees inward for inner thighs).",
            formCues = listOf(
                "Hold peak squeeze for 2 seconds on each rep",
                "Control the return—don't let pads slam shut",
                "Sit upright or lean slightly forward on abductors for upper glute feel"
            ),
            assetFolder = "Thigh_Abductor",
            youtubeUrl = "https://www.youtube.com/watch?v=tu4o4quPv2k",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 6,
            prGroupId = "group_abductors"
        ),
        Exercise(
            id = "legs_calf_raises",
            name = "Calf Raises",
            dayType = WorkoutDayType.LEGS,
            muscleGroup = MuscleGroup.CALVES,
            setsAndReps = "3 × 15",
            isMustPerform = false,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Stand on a step or calf block with knees straight. Drop heels into a deep 2-second stretch at the bottom, then drive straight up onto the balls of your feet.",
            formCues = listOf(
                "Pause 2 seconds in the bottom stretch—no bouncing",
                "Drive high onto big toe & second toe",
                "Slow, full range of motion every rep"
            ),
            assetFolder = "Standing_Calf_Raises",
            youtubeUrl = "https://www.youtube.com/watch?v=baEXLy09Ncc",
            youtubeAuthor = "Jeff Nippard",
            orderIndex = 7,
            defaultSets = 3,
            defaultReps = 15
        ),

        // ==================== PEACH PROGRAM: WORKOUT A (WEEK 1) ====================
        Exercise(
            id = "peach_a_tempo_leg_curl",
            name = "Tempo Seated Leg Curls (X-2-3-1)",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "3–4 × 12–15 (Pyramid)",
            isMustPerform = true,
            methodology = SetMethodology.TEMPO,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 75,
            guidance = "Push the weight down at a normal pace until hard hamstring contraction. Hold contraction 2s, take 3s to control back up, and hold the stretch at the top for 1s. Pyramid weight up so your final set fails at 12–15 reps.",
            formCues = listOf(
                "Tempo: Normal down → 2s hold → 3s up → 1s stretch",
                "Increase weight each set (Pyramid)",
                "Reach failure within 12–15 reps on the final set"
            ),
            assetFolder = "Seated_Leg_Curl",
            youtubeUrl = "https://www.youtube.com/watch?v=xdbEG3xGLI8",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 1,
            prGroupId = "group_seated_leg_curl"
        ),
        Exercise(
            id = "peach_a_deficit_rdl",
            name = "Deficit Romanian Deadlifts",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "3–4 × 5–8 (Pyramid) + 1 × 12–15 (Rep Out)",
            isMustPerform = true,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–3.5 mins",
            defaultRestSeconds = 120,
            guidance = "Stand on a bumper plate or small platform for extra range of motion. Hinge hips back and lower with control as deep as possible, then explode up flexing hamstrings and glutes. Fail in 5–8 reps on your last pyramid set, then rest briefly and do 1 lighter Rep Out set to failure in 12–15 reps.",
            formCues = listOf(
                "Stand on a plate/platform to increase hip-hinge depth",
                "Pyramid up to fail in 5–8 reps first",
                "Drop to a lighter weight for 1 final Rep Out set (12–15 reps)"
            ),
            assetFolder = "Romanian_Deadlift_from_Deficit",
            youtubeUrl = "https://www.youtube.com/watch?v=hu3jRvTc_po",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 2
        ),
        Exercise(
            id = "peach_a_hyper_ss_abductors",
            name = "Hamstring Hyperextensions S/S Abductors",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 20–30 S/S 3 × 12–15 (Pyramid)",
            isMustPerform = true,
            methodology = SetMethodology.SUPER_SET,
            restPeriodLabel = "Super Set (60–90s after pair)",
            defaultRestSeconds = 75,
            guidance = "Perform Hamstring Hyperextensions (20–30 reps, deep hamstring/glute stretch then explosive pull up) immediately followed back-to-back by Seated Abductors (12–15 reps, hold each outward contraction 2–3s, pyramid up).",
            formCues = listOf(
                "Back-to-back Super Set: Hyperextensions → Abductors",
                "Hyperextensions: 20–30 clean reps (bodyweight or weighted)",
                "Abductors: Hold peak squeeze 2–3s, pyramid to failure in 12–15"
            ),
            assetFolder = "Hyperextensions_Back_Extensions",
            youtubeUrl = "https://www.youtube.com/watch?v=9XN23dIEqLE",
            youtubeAuthor = "José Meireles",
            supersetPartnerName = "Seated Abductors (3 × 12–15)",
            orderIndex = 3,
            prGroupId = "group_hyperextensions"
        ),
        Exercise(
            id = "peach_a_split_stance_rdl",
            name = "Split Stance Romanian Deadlift",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "3 × 8–10 / leg (Pyramid)",
            isMustPerform = false,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Take a small step back with one foot keeping that heel elevated (B-stance). Lower weight smoothly for a deep stretch in your front hamstring, then explode up. Start with your weaker side and match reps on the stronger side.",
            formCues = listOf(
                "Keep back heel lifted—85% of weight on front leg",
                "Start with your weaker leg first and match reps",
                "Pyramid up so final set fails in 8–10 reps/leg"
            ),
            assetFolder = "Romanian_Deadlift",
            youtubeUrl = "https://www.youtube.com/watch?v=5fUAdAXu3PI",
            youtubeAuthor = "Luke Selway | Strength Coaching Online",
            orderIndex = 4
        ),
        Exercise(
            id = "peach_a_barbell_glute_bridge",
            name = "Barbell Glute Bridges",
            dayType = WorkoutDayType.PEACH_A,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 5–8 (Pyramid)",
            isMustPerform = true,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–3.5 mins",
            defaultRestSeconds = 120,
            guidance = "Lie flat on the floor with a barbell across your hip crease. Bridge upward hard through your heels, hold the top glute contraction, and lower under control. Pyramid up so your final set fails in the 5–8 rep range.",
            formCues = listOf(
                "Use a barbell pad across hip crease for comfort",
                "Pause and squeeze glutes hard at the top of every rep",
                "Pyramid heavy to fail within 5–8 reps on set 3"
            ),
            assetFolder = "Barbell_Glute_Bridge",
            youtubeUrl = "https://www.youtube.com/watch?v=W86oVlnLqY4",
            youtubeAuthor = "Gerardi Performance",
            orderIndex = 5,
            prGroupId = "group_glute_bridge"
        ),

        // ==================== PEACH PROGRAM: WORKOUT B (WEEK 2) ====================
        Exercise(
            id = "peach_b_prone_leg_curl",
            name = "Prone Leg Curls (Rest-Pause)",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "1 Rest-Pause Set (15–20 total reps)",
            isMustPerform = true,
            methodology = SetMethodology.REST_PAUSE,
            restPeriodLabel = "15s intra-set rest",
            defaultRestSeconds = 15,
            guidance = "Warm up first, then execute 1 brutal Rest-Pause set: curl to failure, rest 15 seconds, curl to failure again, rest 15 seconds, then a final failure round—all with the same weight aiming for 15–20 total reps.",
            formCues = listOf(
                "Imagine doing a biceps curl with your hamstrings",
                "Fail → 15s rest → Fail → 15s rest → Fail (same weight)",
                "Hold peak contraction briefly before controlling down"
            ),
            assetFolder = "Lying_Leg_Curls",
            youtubeUrl = "https://www.youtube.com/watch?v=uNPWyzhzbBI",
            youtubeAuthor = "Ana Katic",
            orderIndex = 1
        ),
        Exercise(
            id = "peach_b_paused_stiff_dl",
            name = "Paused Stiff-Legged Dumbbell Deadlifts",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "3–4 × 5–8 (Pyramid) + 1 × 12–15 (Rep Out)",
            isMustPerform = true,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–3.5 mins",
            defaultRestSeconds = 120,
            guidance = "Hold dumbbells and push hips back with knees almost fully extended until a deep hamstring stretch. Pause 2–3 seconds at the bottom stretch, then pull up flexing hamstrings. Pyramid to fail in 5–8 reps, then perform 1 lighter Rep Out set (12–15 reps).",
            formCues = listOf(
                "Pause 2–3 seconds in the full bottom stretch",
                "Keep knees nearly straight (soft unlock only)",
                "Fail in 5–8 reps first, then lighter Rep Out set (12–15)"
            ),
            assetFolder = "Stiff-Legged_Dumbbell_Deadlift",
            youtubeUrl = "https://www.youtube.com/watch?v=Wou9zVQrAfs",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 2
        ),
        Exercise(
            id = "peach_b_vsquat_good_mornings",
            name = "V-Squat Machine Good Mornings",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 8–10 (Pyramid)",
            isMustPerform = false,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Stand facing the V-Squat support pad in reverse. Un-rack, push hips backward until you feel a deep stretch across hamstrings and glutes, then drive hips forward to squeeze hard. Pyramid up to fail in 8–10 reps.",
            formCues = listOf(
                "Face the back pad in reverse with chest braced",
                "Initiate by pushing hips back—spine stays neutral",
                "Pyramid up to fail in 8–10 reps on final set"
            ),
            assetFolder = "Good_Morning",
            youtubeUrl = "https://www.youtube.com/watch?v=7cpldMZjLOs",
            youtubeAuthor = "Akademiet For Personlig Trening",
            orderIndex = 3
        ),
        Exercise(
            id = "peach_b_standing_single_curl",
            name = "Standing Single-Leg Curl",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsAndReps = "3 × 12–15 / leg (Pyramid)",
            isMustPerform = false,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Use a standing single-leg curl machine (or a leg extension station facing backward). Curl one leg smoothly, squeezing the hamstring hard at the top. Pyramid up to fail in 12–15 reps per leg.",
            formCues = listOf(
                "Can use a leg extension station if gym lacks single-leg curl",
                "Keep working hip pressed against the pad—no swinging",
                "Pyramid up to fail in 12–15 reps/leg"
            ),
            assetFolder = "Lying_Leg_Curls",
            youtubeUrl = "https://www.youtube.com/watch?v=IwcLkHuH7iw",
            youtubeAuthor = "Virtual Trainer - Jhonbafit",
            orderIndex = 4
        ),
        Exercise(
            id = "peach_b_abductors_drop",
            name = "Abductors (Last Set Double Drop Set)",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 12–15 (Pyramid + 2× Drop)",
            isMustPerform = true,
            methodology = SetMethodology.DOUBLE_DROP_SET,
            restPeriodLabel = "45–90 secs",
            defaultRestSeconds = 60,
            guidance = "Start with legs together, push outward and hold the contraction for 2–3 seconds before controlling back. Pyramid up so set 3 fails at 12–15 reps, then immediately drop the weight twice (Double Drop Set) to failure each time!",
            formCues = listOf(
                "Hold outward contraction 2–3 seconds every rep",
                "Pyramid up for sets 1–3 to fail in 12–15 reps",
                "On final set: fail → drop weight → fail → drop weight → fail"
            ),
            assetFolder = "Thigh_Abductor",
            youtubeUrl = "https://www.youtube.com/watch?v=tu4o4quPv2k",
            youtubeAuthor = "Andrew Kwong (DeltaBolic)",
            orderIndex = 5,
            prGroupId = "group_abductors"
        ),
        Exercise(
            id = "peach_b_reverse_lunges",
            name = "Reverse Lunges",
            dayType = WorkoutDayType.PEACH_B,
            muscleGroup = MuscleGroup.GLUTES,
            setsAndReps = "3 × 8–10 / leg (Pyramid)",
            isMustPerform = false,
            methodology = SetMethodology.PYRAMID,
            restPeriodLabel = "1–2 mins",
            defaultRestSeconds = 90,
            guidance = "Take a big step backward into a controlled lunge. Drive back up through your front heel focusing on contracting that glute, and hold the glute squeeze 1–2 seconds before alternating legs. Pyramid up to fail at 8–10 reps/leg.",
            formCues = listOf(
                "Slight forward torso lean loads the front glute more",
                "Push through the front heel and hold glute squeeze 1–2s",
                "Use dumbbells, kettlebells, barbell, or bodyweight"
            ),
            assetFolder = "Dumbbell_Lunges",
            youtubeUrl = "https://www.youtube.com/watch?v=J9MpoAQCjos",
            youtubeAuthor = "The Strength Center",
            orderIndex = 6
        ),

        // ==================== REST DAY: CARDIO & HIIT (PDF 1) ====================
        Exercise(
            id = "cardio_incline_walk",
            name = "Incline Treadmill Walking",
            dayType = WorkoutDayType.REST_CARDIO,
            muscleGroup = MuscleGroup.CARDIO,
            setsAndReps = "30 mins",
            isMustPerform = true,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "Steady Zone 2",
            defaultRestSeconds = 60,
            guidance = "Walk at a brisk pace on a challenging incline for 30 minutes without holding onto the rails so your glutes, hamstrings, and core stay engaged.",
            formCues = listOf(
                "Hands off the handrails—natural arm swing",
                "Set incline 8–12% at a comfortable brisk speed",
                "Keep chest tall and stride smoothly"
            ),
            assetFolder = "Walking_Treadmill",
            youtubeUrl = "https://www.youtube.com/watch?v=2t9LlXV-fUA",
            youtubeAuthor = "Real Arjun Fitness",
            defaultDurationMinutes = 30,
            orderIndex = 1
        ),
        Exercise(
            id = "cardio_elliptical_stairmaster",
            name = "Elliptical / Stairmaster",
            dayType = WorkoutDayType.REST_CARDIO,
            muscleGroup = MuscleGroup.CARDIO,
            setsAndReps = "15 mins Elliptical / 15 mins Stairmaster",
            isMustPerform = false,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30–45 mins total cardio",
            defaultRestSeconds = 60,
            guidance = "Split 15 minutes on the Elliptical and 15 minutes on the Stairmaster (or pick 30 mins of your favorite) with upright posture and full-foot steps.",
            formCues = listOf(
                "Place full foot on each stair—avoid tiptoeing",
                "Keep light fingertips on rails for balance only",
                "Maintain steady breathing rhythm"
            ),
            assetFolder = "Stairmaster",
            youtubeUrl = "https://www.youtube.com/watch?v=LM9lgFK4mkk",
            youtubeAuthor = "Gerardi Performance",
            defaultDurationMinutes = 15,
            orderIndex = 2
        ),
        Exercise(
            id = "cardio_bodyweight_hiit",
            name = "Bodyweight HIIT Finisher",
            dayType = WorkoutDayType.REST_CARDIO,
            muscleGroup = MuscleGroup.CARDIO,
            setsAndReps = "10–15 mins (30–45m total session)",
            isMustPerform = false,
            methodology = SetMethodology.TIMED_HOLD,
            restPeriodLabel = "30s work / 30s rest",
            defaultRestSeconds = 30,
            guidance = "Pair rest-day cardio with light bodyweight HIIT intervals (squat pulses, mountain climbers, jumping jacks, glute kickbacks) to reach 30–45 total active minutes.",
            formCues = listOf(
                "30 seconds crisp work, 30 seconds recovery × 10–15 rounds",
                "Prioritize clean form over frantic speed",
                "Finish with the Stretching Guide cooldown"
            ),
            assetFolder = "Bodyweight_Squat",
            youtubeUrl = "https://www.youtube.com/watch?v=eFEVKmp3M4g",
            youtubeAuthor = "Oliver Sjostrom",
            defaultDurationMinutes = 15,
            orderIndex = 3
        )
    )
}
