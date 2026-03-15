package com.sharuque.sol.data.oura

import com.sharuque.sol.BuildConfig
import com.sharuque.sol.domain.models.HealthSnapshot
import com.sharuque.sol.domain.models.HrvTrend
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OuraApiClient @Inject constructor(
    private val httpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val baseUrl = "https://api.ouraring.com/v2"

    suspend fun getDailyReadiness(date: LocalDate = LocalDate.now()): OuraReadiness? {
        return try {
            val response = get("/usercollection/daily_readiness?start_date=$date&end_date=$date")
            val result = json.decodeFromString<OuraCollectionResponse<OuraReadiness>>(response)
            result.data.firstOrNull()
        } catch (e: Exception) { null }
    }

    suspend fun getDailySleep(date: LocalDate = LocalDate.now()): OuraSleep? {
        return try {
            val response = get("/usercollection/daily_sleep?start_date=$date&end_date=$date")
            val result = json.decodeFromString<OuraCollectionResponse<OuraSleep>>(response)
            result.data.firstOrNull()
        } catch (e: Exception) { null }
    }

    suspend fun getDailyActivity(date: LocalDate = LocalDate.now()): OuraActivity? {
        return try {
            val response = get("/usercollection/daily_activity?start_date=$date&end_date=$date")
            val result = json.decodeFromString<OuraCollectionResponse<OuraActivity>>(response)
            result.data.firstOrNull()
        } catch (e: Exception) { null }
    }

    suspend fun getHeartRate(date: LocalDate = LocalDate.now()): List<OuraHeartRate> {
        return try {
            val response = get("/usercollection/heartrate?start_datetime=${date}T00:00:00&end_datetime=${date}T23:59:59")
            json.decodeFromString<OuraCollectionResponse<OuraHeartRate>>(response).data
        } catch (e: Exception) { emptyList() }
    }

    /**
     * Assembles a complete HealthSnapshot for today from multiple Oura endpoints.
     */
    suspend fun getTodaySnapshot(): HealthSnapshot {
        val readiness = getDailyReadiness()
        val sleep = getDailySleep()
        val activity = getDailyActivity()

        // Compute HRV trend from last 7 days
        val last7HrvValues = (0..6).mapNotNull { daysAgo ->
            getDailyReadiness(LocalDate.now().minusDays(daysAgo.toLong()))?.contributors?.hrvBalance
        }
        val hrvTrend = computeHrvTrend(last7HrvValues)

        return HealthSnapshot(
            date = LocalDate.now(),
            readinessScore = readiness?.score,
            sleepScore = sleep?.score,
            activityScore = activity?.score,
            hrv = readiness?.contributors?.hrvBalance,
            restingHr = readiness?.contributors?.restingHeartRate,
            steps = activity?.steps,
            activeCalories = activity?.activeCalories,
            bodyTempDelta = readiness?.temperatureDeviation,
            respiratoryRate = sleep?.averageBreath,
            sleepTotalMinutes = sleep?.totalSleepDuration?.let { it / 60 },
            sleepDeepMinutes = sleep?.contributors?.deepSleep,
            sleepRemMinutes = sleep?.contributors?.remSleep,
            sleepEfficiency = sleep?.efficiency?.toFloat(),
            hrvTrend = hrvTrend
        )
    }

    private fun computeHrvTrend(values: List<Int>): HrvTrend {
        if (values.size < 3) return HrvTrend.STABLE
        val recent = values.take(3).average()
        val older = values.drop(3).average()
        return when {
            recent > older * 1.05 -> HrvTrend.RISING
            recent < older * 0.95 -> HrvTrend.FALLING
            else -> HrvTrend.STABLE
        }
    }

    private fun get(path: String): String {
        val request = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer ${BuildConfig.OURA_API_KEY}")
            .build()
        val response = httpClient.newCall(request).execute()
        return response.body?.string() ?: throw Exception("Empty Oura response")
    }
}

// ─── Oura Response Models ─────────────────────────────────────────────────────

@Serializable
data class OuraCollectionResponse<T>(
    val data: List<T>
)

@Serializable
data class OuraReadiness(
    val id: String,
    val day: String,
    val score: Int? = null,
    val contributors: ReadinessContributors = ReadinessContributors(),
    @SerialName("temperature_deviation") val temperatureDeviation: Float? = null,
    @SerialName("temperature_trend_deviation") val temperatureTrendDeviation: Float? = null
)

@Serializable
data class ReadinessContributors(
    @SerialName("hrv_balance") val hrvBalance: Int? = null,
    @SerialName("resting_heart_rate") val restingHeartRate: Int? = null,
    @SerialName("recovery_index") val recoveryIndex: Int? = null,
    @SerialName("sleep_balance") val sleepBalance: Int? = null
)

@Serializable
data class OuraSleep(
    val id: String,
    val day: String,
    val score: Int? = null,
    val contributors: SleepContributors = SleepContributors(),
    @SerialName("total_sleep_duration") val totalSleepDuration: Int? = null,
    val efficiency: Int? = null,
    @SerialName("average_breath") val averageBreath: Float? = null
)

@Serializable
data class SleepContributors(
    @SerialName("deep_sleep") val deepSleep: Int? = null,
    @SerialName("rem_sleep") val remSleep: Int? = null,
    @SerialName("timing") val timing: Int? = null,
    @SerialName("total_sleep") val totalSleep: Int? = null
)

@Serializable
data class OuraActivity(
    val id: String,
    val day: String,
    val score: Int? = null,
    val steps: Int? = null,
    @SerialName("active_calories") val activeCalories: Int? = null,
    @SerialName("total_calories") val totalCalories: Int? = null,
    @SerialName("high_activity_time") val highActivityTime: Int? = null
)

@Serializable
data class OuraHeartRate(
    val bpm: Int,
    val source: String,
    val timestamp: String
)
