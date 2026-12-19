package com.sculptflow.domain.model

object BoyfriendPerksCatalog {
    val definitions: List<PerkDefinition> = listOf(
        PerkDefinition(
            id = "perk_streak_7",
            streakTargetDays = 7,
            defaultTitle = "Iced Coffee or Smoothie Treat",
            defaultSubtitle = "7 continuous days! Post-workout drink on your boyfriend."
        ),
        PerkDefinition(
            id = "perk_streak_15",
            streakTargetDays = 15,
            defaultTitle = "Chocolate from Boyfriend",
            defaultSubtitle = "15 continuous days! Redeem your favorite chocolate treat."
        ),
        PerkDefinition(
            id = "perk_streak_30",
            streakTargetDays = 30,
            defaultTitle = "Dessert Treat",
            defaultSubtitle = "30 continuous days! Your choice of ice cream, waffles, cake, or pastry."
        ),
        PerkDefinition(
            id = "perk_streak_45",
            streakTargetDays = 45,
            defaultTitle = "Cheat Meal Pick",
            defaultSubtitle = "45 continuous days! Pick your favorite cheat meal craving."
        ),
        PerkDefinition(
            id = "perk_streak_60",
            streakTargetDays = 60,
            defaultTitle = "Cozy Movie & Snack Night",
            defaultSubtitle = "60 continuous days! Movie of your choice + favorite snacks."
        ),
        PerkDefinition(
            id = "perk_streak_90",
            streakTargetDays = 90,
            defaultTitle = "Wish Anything!",
            defaultSubtitle = "90 continuous days!! Golden Ticket: make one wish to your boyfriend."
        )
    )
}
