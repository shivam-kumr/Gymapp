package com.sculptflow.domain.model

/** The rewards. Each subtitle is a small love note, written as if he wrote it. */
object BoyfriendPerksCatalog {
    val definitions: List<PerkDefinition> = listOf(
        PerkDefinition(
            id = "perk_streak_7",
            kind = PerkKind.STREAK,
            target = 7,
            defaultTitle = "Iced coffee or smoothie",
            defaultSubtitle = "A whole week of you showing up! First sip is on me, pretty."
        ),
        PerkDefinition(
            id = "perk_streak_15",
            kind = PerkKind.STREAK,
            target = 15,
            defaultTitle = "Chocolate, your favorite",
            defaultSubtitle = "Fifteen days strong. Something sweet for my sweetest."
        ),
        PerkDefinition(
            id = "perk_streak_30",
            kind = PerkKind.STREAK,
            target = 30,
            defaultTitle = "Dessert date",
            defaultSubtitle = "A whole month! Waffles, cake or ice cream? Yes to all of it."
        ),
        PerkDefinition(
            id = "perk_streak_45",
            kind = PerkKind.STREAK,
            target = 45,
            defaultTitle = "Cheat meal, your pick",
            defaultSubtitle = "You choose, I order. I won't steal your fries. Okay, maybe one."
        ),
        PerkDefinition(
            id = "perk_streak_60",
            kind = PerkKind.STREAK,
            target = 60,
            defaultTitle = "Movie and snack night",
            defaultSubtitle = "Your movie, your snacks, zero complaints. Together or on a call."
        ),
        PerkDefinition(
            id = "perk_streak_90",
            kind = PerkKind.STREAK,
            target = 90,
            defaultTitle = "One wish, anything",
            defaultSubtitle = "Ninety days. I'm so proud of you. Name it and it's yours."
        ),
        PerkDefinition(
            id = "perk_total_25",
            kind = PerkKind.TOTAL_DAYS,
            target = 25,
            defaultTitle = "Snack delivery",
            defaultSubtitle = "Twenty-five! Your favorite snacks are on their way to you."
        ),
        PerkDefinition(
            id = "perk_total_50",
            kind = PerkKind.TOTAL_DAYS,
            target = 50,
            defaultTitle = "Breakfast in bed",
            defaultSubtitle = "Fifty workouts. Keep this one for our next morning together.",
            savedForLater = true
        ),
        PerkDefinition(
            id = "perk_total_100",
            kind = PerkKind.TOTAL_DAYS,
            target = 100,
            defaultTitle = "Flowers at your door",
            defaultSubtitle = "One hundred! Something pretty for someone unstoppable."
        ),
        PerkDefinition(
            id = "perk_total_150",
            kind = PerkKind.TOTAL_DAYS,
            target = 150,
            defaultTitle = "Spa day, on me",
            defaultSubtitle = "150 days of hard work. Go get pampered, the bill is mine."
        ),
        PerkDefinition(
            id = "perk_total_200",
            kind = PerkKind.TOTAL_DAYS,
            target = 200,
            defaultTitle = "New gym outfit",
            defaultSubtitle = "Two hundred! Pick the set you've been eyeing, it's on me."
        ),
        PerkDefinition(
            id = "perk_total_250",
            kind = PerkKind.TOTAL_DAYS,
            target = 250,
            defaultTitle = "Day trip together",
            defaultSubtitle = "250! You pick the place, I plan the whole day."
        ),
        PerkDefinition(
            id = "perk_total_300",
            kind = PerkKind.TOTAL_DAYS,
            target = 300,
            defaultTitle = "A photo book of us",
            defaultSubtitle = "Three hundred days. I made you a book of my favorite moments."
        ),
        PerkDefinition(
            id = "perk_total_365",
            kind = PerkKind.TOTAL_DAYS,
            target = 365,
            defaultTitle = "Fancy dinner date",
            defaultSubtitle = "365 workouts, a whole year of you. Dress up, I'm taking you out."
        ),
        PerkDefinition(
            id = "perk_first_goal",
            kind = PerkKind.FIRST_GOAL,
            target = 1,
            defaultTitle = "A handwritten letter",
            defaultSubtitle = "You said you'd do it, and you did. I wrote you something."
        ),
        PerkDefinition(
            id = "perk_records_10",
            kind = PerkKind.RECORDS,
            target = 10,
            defaultTitle = "You win every argument",
            defaultSubtitle = "For a whole day. Ten records? Fine, you're right about everything."
        )
    )

    fun of(kind: PerkKind): List<PerkDefinition> = definitions.filter { it.kind == kind }
}
