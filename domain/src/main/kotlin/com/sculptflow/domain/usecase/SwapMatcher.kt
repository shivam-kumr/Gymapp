package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup

/** What the body does in an exercise. A good swap trains the same movement, not just the same muscle. */
enum class MovementPattern {
    CHEST_PRESS, CHEST_FLY, PULLOVER,
    OVERHEAD_PRESS, LATERAL_RAISE, FRONT_RAISE, REAR_DELT, UPRIGHT_ROW, SHRUG,
    VERTICAL_PULL, ROW, BACK_EXTENSION,
    CURL, TRICEPS_EXTENSION, TRICEPS_PRESS,
    SQUAT, LUNGE, KNEE_EXTENSION, KNEE_CURL, HINGE, GLUTE_BRIDGE, GLUTE_KICKBACK, HIP_ABDUCTION,
    CALF_RAISE,
    CRUNCH, LEG_RAISE, PLANK, CORE_TWIST
}

/** Where it is done. When one station is taken, the useful swap is at another one. */
enum class SwapStation { MACHINE, DUMBBELL, CABLE, BARBELL, SMITH, FLOOR, HOME }

/**
 * Reads movement and station from an exercise's name and muscle, and orders the whole catalog as
 * stand-ins for one exercise. The catalog has no such fields and is alphabetical, so without this
 * the first match for any muscle is some "Barbell ..." lift.
 */
object SwapMatcher {

    private fun words(pattern: String) = Regex("\\b(?:$pattern)\\b", RegexOption.IGNORE_CASE)

    // Order matters: the first rule that matches wins ("good morning" before "squat").
    private val chest = listOf(
        words("fly|flys|flyes|flies|crossover|butterfly|pec dec|pec deck") to MovementPattern.CHEST_FLY,
        words("pullover") to MovementPattern.PULLOVER,
        words("press|push[- ]?ups?") to MovementPattern.CHEST_PRESS
    )
    private val shoulders = listOf(
        words("rotations?|stretch") to null,
        words("rear|face pulls?|reverse (?:fly|pec)|bent over lateral|pull apart|snow angels") to MovementPattern.REAR_DELT,
        words("front (?:lateral )?raises?") to MovementPattern.FRONT_RAISE,
        words("(?:lateral|side) raises?") to MovementPattern.LATERAL_RAISE,
        words("upright row") to MovementPattern.UPRIGHT_ROW,
        words("shrugs?") to MovementPattern.SHRUG,
        words("press|pike push[- ]?ups") to MovementPattern.OVERHEAD_PRESS
    )
    private val back = listOf(
        words("upright row") to MovementPattern.UPRIGHT_ROW,
        words("shrugs?") to MovementPattern.SHRUG,
        words("pullover") to MovementPattern.PULLOVER,
        words("pull[- ]?downs?|pull[- ]?ups?|chin[- ]?ups?") to MovementPattern.VERTICAL_PULL,
        words("deadlifts?|rack pulls?") to MovementPattern.HINGE,
        words("hyper ?extensions?|back extensions?|superman") to MovementPattern.BACK_EXTENSION,
        words("rows?|rowing|cable pulls") to MovementPattern.ROW
    )
    private val arms = listOf(
        words("wrist") to null,
        words("curls?") to MovementPattern.CURL,
        words("dips?|bench press|barbell press|push[- ]?ups?") to MovementPattern.TRICEPS_PRESS,
        words("push ?downs?|pulldown|extensions?|ext|skull crushers?|kickbacks?") to MovementPattern.TRICEPS_EXTENSION
    )
    private val legs = listOf(
        words("hyper ?extensions?") to MovementPattern.BACK_EXTENSION,
        words("leg extensions?") to MovementPattern.KNEE_EXTENSION,
        words("(?:leg|hamstring) curls?|single-leg curl") to MovementPattern.KNEE_CURL,
        words("abduct(?:ion|ors?)|adduct(?:ion|ors?)|adductor|clam|fire hydrant") to MovementPattern.HIP_ABDUCTION,
        words("good[- ]?mornings?|deadlifts?|pull through|hip hinge|hip extensors") to MovementPattern.HINGE,
        words("bridges?|hip thrust|frog pumps") to MovementPattern.GLUTE_BRIDGE,
        words("kickbacks|donkey kicks") to MovementPattern.GLUTE_KICKBACK,
        words("lunges?|split squats?|step ups?|single leg squats") to MovementPattern.LUNGE,
        words("squats?|leg press") to MovementPattern.SQUAT
    )
    private val calves = listOf(words("calf") to MovementPattern.CALF_RAISE)
    private val core = listOf(
        words("twists?|twisting|oblique|side bends?|wood ?chop(?:per)?s?|rotations?") to MovementPattern.CORE_TWIST,
        words("planks?|hold") to MovementPattern.PLANK,
        words("leg raises?|knee raises?|flutter kicks?|scissors?") to MovementPattern.LEG_RAISE,
        words("crunch(?:es)?|sit[- ]?ups?") to MovementPattern.CRUNCH
    )

    fun patternOf(exercise: Exercise): MovementPattern? {
        val rules = when (exercise.muscleGroup) {
            MuscleGroup.CHEST -> chest
            MuscleGroup.SHOULDERS -> shoulders
            MuscleGroup.BACK -> back
            MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS -> arms
            MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES -> legs
            MuscleGroup.CALVES -> calves
            MuscleGroup.ABS_CORE -> core
            else -> return null
        }
        return rules.firstOrNull { (regex, _) -> regex.containsMatchIn(exercise.name) }?.second
    }

    private val home = words("backpack|chair|ball|band|tube|towel|bottle|wall|sofa")
    private val smith = words("smith")
    private val cable = words("cable|pulley|rope|pull ?down|pushdown|seated row(?:ing)?")
    private val dumbbell = words("dumbbells?|db|kettlebell|goblet|hammer")
    private val barbell = words("barbell|e?z bar|t bar|deadlifts?|skull crushers?|bench press")
    private val machine = words(
        "machine|lever|leg press|leg curls?|leg extensions?|pec dec|pec deck|hack|pendulum|technogym|" +
            "isolateral|calf press(?:es)?|abductors?|adductors?|hip abduction|hip adduction"
    )
    private val floor = words("side lying|bodyweight|floor|push[- ]?ups?")

    fun stationOf(exercise: Exercise): SwapStation = exercise.name.let { name ->
        when {
            home.containsMatchIn(name) -> SwapStation.HOME
            smith.containsMatchIn(name) -> SwapStation.SMITH
            cable.containsMatchIn(name) -> SwapStation.CABLE
            dumbbell.containsMatchIn(name) -> SwapStation.DUMBBELL
            floor.containsMatchIn(name) -> SwapStation.FLOOR
            machine.containsMatchIn(name) -> SwapStation.MACHINE
            barbell.containsMatchIn(name) -> SwapStation.BARBELL
            else -> SwapStation.FLOOR
        }
    }

    /** Same movement, both known. */
    fun sameMovement(a: Exercise, b: Exercise): Boolean =
        patternOf(a)?.let { it == patternOf(b) } ?: false

    /** Everything the ordering needs, worked out once per exercise because the regexes add up. */
    class Candidate(val exercise: Exercise) {
        internal val pattern = patternOf(exercise)
        internal val station = stationOf(exercise)
        internal val warmUpLike = SwapQuality.rank(exercise) == 3
        internal val rank = SwapQuality.rank(exercise)
    }

    /**
     * Stand-ins for [original], best first: the same movement, one station after the other with the
     * original's own station last, then the same movement at home, then anything else for the muscle.
     */
    fun rankFor(original: Exercise, catalog: List<Candidate>): List<Exercise> {
        val pattern = patternOf(original)
        val ownStation = stationOf(original)
        val others = catalog.filter { it.exercise.id != original.id }
        val sameMove = if (pattern == null) emptyList() else others.filter { it.pattern == pattern }

        val (gym, rest) = sameMove.partition { it.station != SwapStation.HOME && !it.warmUpLike }
        val byStation = gym
            // A short name is the plain version of a lift ("Dumbbell Fly - Flat"), a long one a variation.
            .sortedWith(
                compareBy({ it.exercise.muscleGroup != original.muscleGroup }, { it.exercise.name.length })
            )
            .groupBy { it.station }
        val (ownQueue, otherQueues) = SwapStation.entries
            .mapNotNull { station -> byStation[station]?.let { station to it } }
            .partition { it.first == ownStation }
        val mixed = roundRobin(otherQueues.map { it.second }) + ownQueue.flatMap { it.second }

        val sameMuscle = others
            .filter { it.exercise.muscleGroup == original.muscleGroup }
            .sortedBy { it.rank }
        return (mixed + rest.sortedBy { it.rank } + sameMuscle).map { it.exercise }.distinctBy { it.id }
    }

    private fun <T> roundRobin(queues: List<List<T>>): List<T> {
        val longest = queues.maxOfOrNull { it.size } ?: 0
        return (0 until longest).flatMap { i -> queues.mapNotNull { it.getOrNull(i) } }
    }
}
