package com.tapelog.app.ui.nav

import com.tapelog.app.domain.ProgressMetric

object Routes {
    const val HOME = "home"
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val STRENGTH = "strength_records"
    const val WORKOUTS = "workouts"
    const val WORKOUT_ACTIVE = "workout/active"
    const val WORKOUT_ROUTINES = "workout/routines"
    const val WORKOUT_EXERCISES = "workout/exercises"
    const val WORKOUT_HISTORY = "workout/history"
    const val WORKOUT_STATS = "workout/stats"
    const val EDIT = "edit/{recordId}"
    const val DETAIL = "detail/{recordId}"
    const val COMPARE = "compare"
    const val PHOTO_VIEWER = "viewer/{photoId}"

    const val ANALYTICS = "analytics"
    const val ANALYTICS_PATTERN = "analytics?metric={metric}"
    const val PHOTO_PROGRESS = "photo_progress"
    const val CALC_RECOMP = "calc_recomp"
    const val STRENGTH_EDIT = "strength/edit/{strengthId}"
    const val ROUTINE_DETAIL = "routine/{routineId}"

    const val CALC_FFMI = "calc_ffmi"
    const val CALC_CALORIES = "calc_calories"
    const val CALC_ONERM = "calc_onerm"
    const val CALC_PLATES = "calc_plates"
    const val CALC_PHOTOS = "calc_photos"
    const val CALC_MISC = "calc_misc"

    const val CALC_MENU = "calc_menu"
    const val DASHBOARD_CUSTOMIZE = "dashboard_customize"
    const val SETTINGS = "settings"

    fun edit(recordId: Long) = "edit/$recordId"
    fun detail(recordId: Long) = "detail/$recordId"
    fun viewer(photoId: Long) = "viewer/$photoId"
    fun strengthEdit(strengthId: Long) = "strength/edit/$strengthId"
    fun routineDetail(routineId: Long) = "routine/$routineId"
    fun analytics(metric: ProgressMetric = ProgressMetric.WEIGHT) = "$ANALYTICS?metric=${metric.name}"
}
