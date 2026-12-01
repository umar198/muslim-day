package com.muslimplanner.navigation

/** Routes are deliberately local UI state; they contain no user identity or server state. */
sealed class PlannerDestination(
    val route: String,
    val title: String,
) {
    data object Dashboard : PlannerDestination("dashboard", "Сегодня")
    data object Prayers : PlannerDestination("prayers", "Молитвы")
    data object Planner : PlannerDestination("planner", "Планировщик")
    data object Activity : PlannerDestination("activity", "Активность")
    data object More : PlannerDestination("more", "Ещё")
    data object Habits : PlannerDestination("habits", "Привычки")
    data object Finance : PlannerDestination("finance", "Финансы")
    data object Settings : PlannerDestination("settings", "Настройки")
    data object Premium : PlannerDestination("premium", "Premium")
}

val bottomDestinations = listOf(
    PlannerDestination.Dashboard,
    PlannerDestination.Prayers,
    PlannerDestination.Planner,
    PlannerDestination.Activity,
    PlannerDestination.More,
)

val primaryDestinationRoutes = bottomDestinations.map(PlannerDestination::route).toSet()

fun destinationForRoute(route: String?): PlannerDestination = when (route) {
    PlannerDestination.Prayers.route -> PlannerDestination.Prayers
    PlannerDestination.Planner.route -> PlannerDestination.Planner
    PlannerDestination.Activity.route -> PlannerDestination.Activity
    PlannerDestination.More.route -> PlannerDestination.More
    PlannerDestination.Habits.route -> PlannerDestination.Habits
    PlannerDestination.Finance.route -> PlannerDestination.Finance
    PlannerDestination.Settings.route -> PlannerDestination.Settings
    PlannerDestination.Premium.route -> PlannerDestination.Premium
    else -> PlannerDestination.Dashboard
}
