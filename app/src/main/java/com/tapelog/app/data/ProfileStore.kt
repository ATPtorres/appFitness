package com.tapelog.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tapelog.app.domain.DashboardWatchlist
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.CompareBaseline
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.Sex
import com.tapelog.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.profileDataStore by preferencesDataStore(name = "tapelog_profile")

class ProfileStore(private val context: Context) {

    private object Keys {
        val AGE = intPreferencesKey("age")
        val SEX = stringPreferencesKey("sex")
        val HEIGHT = doublePreferencesKey("height_cm")
        val ACTIVITY = stringPreferencesKey("activity")
        val UNIT = stringPreferencesKey("unit")
        val BAR = doublePreferencesKey("bar_kg")
        val BAR_UNIT_MIGRATED = booleanPreferencesKey("bar_unit_migrated")
        val PLATES = stringPreferencesKey("plates_csv")
        val BASELINE = stringPreferencesKey("baseline")
        val DASHBOARD_METRICS = stringPreferencesKey("dashboard_metrics")
        val PRIMARY_MUSCLE_WEIGHT = doublePreferencesKey("primary_muscle_set_weight")
        val SECONDARY_MUSCLE_WEIGHT = doublePreferencesKey("secondary_muscle_set_weight")
        val INCLUDE_INDIRECT_MUSCLE_VOLUME = booleanPreferencesKey("include_indirect_muscle_volume")
        val TRAINING_REMINDER_ENABLED = booleanPreferencesKey("training_reminder_enabled")
        val TRAINING_REMINDER_HOUR = intPreferencesKey("training_reminder_hour")
        val TRAINING_REMINDER_MINUTE = intPreferencesKey("training_reminder_minute")
        val WEIGHIN_REMINDER_ENABLED = booleanPreferencesKey("weighin_reminder_enabled")
        val WEIGHIN_REMINDER_HOUR = intPreferencesKey("weighin_reminder_hour")
        val WEIGHIN_REMINDER_MINUTE = intPreferencesKey("weighin_reminder_minute")
    }

    val profile: Flow<Profile> = context.profileDataStore.data.map { p ->
        val storedUnit = p[Keys.UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.KG
        val storedBar = p[Keys.BAR] ?: 20.0
        val barInKg = if (p[Keys.BAR_UNIT_MIGRATED] != true && storedUnit == WeightUnit.LB)
            storedBar / 2.2046226218 else storedBar
        Profile(
            age = p[Keys.AGE],
            sex = p[Keys.SEX]?.let { runCatching { Sex.valueOf(it) }.getOrNull() },
            heightCm = p[Keys.HEIGHT],
            activityLevel = p[Keys.ACTIVITY]
                ?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() } ?: ActivityLevel.MODERATE,
            preferredUnit = storedUnit,
            defaultBarWeightKg = barInKg,
            platesKgCsv = p[Keys.PLATES] ?: "25,20,15,10,5,2.5,1.25",
            compareBaseline = p[Keys.BASELINE]
                ?.let { runCatching { CompareBaseline.valueOf(it) }.getOrNull() } ?: CompareBaseline.LAST,
            primaryMuscleSetWeight = p[Keys.PRIMARY_MUSCLE_WEIGHT] ?: 1.0,
            secondaryMuscleSetWeight = p[Keys.SECONDARY_MUSCLE_WEIGHT] ?: 0.5,
            includeIndirectMuscleVolume = p[Keys.INCLUDE_INDIRECT_MUSCLE_VOLUME] ?: true,
            trainingReminderEnabled = p[Keys.TRAINING_REMINDER_ENABLED] ?: false,
            trainingReminderHour = p[Keys.TRAINING_REMINDER_HOUR] ?: 18,
            trainingReminderMinute = p[Keys.TRAINING_REMINDER_MINUTE] ?: 0,
            weighInReminderEnabled = p[Keys.WEIGHIN_REMINDER_ENABLED] ?: false,
            weighInReminderHour = p[Keys.WEIGHIN_REMINDER_HOUR] ?: 8,
            weighInReminderMinute = p[Keys.WEIGHIN_REMINDER_MINUTE] ?: 0,
        )
    }

    val dashboardMetrics: Flow<List<ProgressMetric>> = context.profileDataStore.data.map { p ->
        DashboardWatchlist.parse(p[Keys.DASHBOARD_METRICS])
    }

    suspend fun update(transform: (Profile) -> Profile) {
        val current = profile.first()
        val next = transform(current)
        context.profileDataStore.edit { p ->
            next.age?.let { p[Keys.AGE] = it } ?: p.remove(Keys.AGE)
            next.sex?.let { p[Keys.SEX] = it.name } ?: p.remove(Keys.SEX)
            next.heightCm?.let { p[Keys.HEIGHT] = it } ?: p.remove(Keys.HEIGHT)
            p[Keys.ACTIVITY] = next.activityLevel.name
            p[Keys.UNIT] = next.preferredUnit.name
            p[Keys.BAR] = next.defaultBarWeightKg
            p[Keys.BAR_UNIT_MIGRATED] = true
            p[Keys.PLATES] = next.platesKgCsv
            p[Keys.BASELINE] = next.compareBaseline.name
            p[Keys.PRIMARY_MUSCLE_WEIGHT] = next.primaryMuscleSetWeight
            p[Keys.SECONDARY_MUSCLE_WEIGHT] = next.secondaryMuscleSetWeight
            p[Keys.INCLUDE_INDIRECT_MUSCLE_VOLUME] = next.includeIndirectMuscleVolume
            p[Keys.TRAINING_REMINDER_ENABLED] = next.trainingReminderEnabled
            p[Keys.TRAINING_REMINDER_HOUR] = next.trainingReminderHour
            p[Keys.TRAINING_REMINDER_MINUTE] = next.trainingReminderMinute
            p[Keys.WEIGHIN_REMINDER_ENABLED] = next.weighInReminderEnabled
            p[Keys.WEIGHIN_REMINDER_HOUR] = next.weighInReminderHour
            p[Keys.WEIGHIN_REMINDER_MINUTE] = next.weighInReminderMinute
        }
    }

    suspend fun setDashboardMetrics(metrics: List<ProgressMetric>) {
        context.profileDataStore.edit { p ->
            p[Keys.DASHBOARD_METRICS] = DashboardWatchlist.serialize(metrics)
        }
    }
}
