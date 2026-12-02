package com.tapelog.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.domain.ProgressMetric
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileStoreWatchlistTest {

    @Test
    fun watchlistOrderAndEmptySelectionArePersistedInDataStore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = ProfileStore(context)
        val metrics = listOf(
            ProgressMetric.BENCH,
            ProgressMetric.WEIGHT,
            ProgressMetric.SBD_TOTAL,
            ProgressMetric.FOREARM,
        )

        store.setDashboardMetrics(metrics)
        assertEquals(metrics, withTimeout(5_000) { store.dashboardMetrics.first() })

        store.setDashboardMetrics(emptyList())
        assertEquals(emptyList<ProgressMetric>(), withTimeout(5_000) { store.dashboardMetrics.first() })
    }
}
