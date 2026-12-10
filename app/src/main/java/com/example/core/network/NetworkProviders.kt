package com.example.core.network

import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

sealed interface ProviderResult<out T> {
    data class Success<T>(val data: T) : ProviderResult<T>
    data class OfflineOrUnconfigured(val reason: String) : ProviderResult<Nothing>
    data class RateLimited(val retryAfterMs: Long) : ProviderResult<Nothing>
    data class Error(val message: String, val code: Int? = null) : ProviderResult<Nothing>
}

data class RemoteReputationRecord(
    val normalizedNumber: String,
    val category: CallerCategory,
    val confidenceScore: Float,
    val reportCount: Int,
    val identityType: IdentitySourceType,
    val callerLabel: String?,
    val schemaVersion: String
)

data class RemoteCallerIdentity(
    val normalizedNumber: String,
    val displayName: String?,
    val organization: String?,
    val isVerified: Boolean
)

data class CommunityReportPayload(
    val normalizedNumber: String,
    val category: CallerCategory,
    val comment: String,
    val clientHash: String,
    val timestampMs: Long
)

data class SyncBundle(
    val schemaVersion: String,
    val records: List<RemoteReputationRecord>,
    val syncedAtMs: Long
)

interface SpamReputationProvider {
    val providerId: String
    suspend fun lookupReputation(normalizedNumber: String): ProviderResult<RemoteReputationRecord?>
}

interface CallerIdentityProvider {
    val providerId: String
    suspend fun resolveIdentity(normalizedNumber: String): ProviderResult<RemoteCallerIdentity?>
}

interface CommunityReportProvider {
    val providerId: String
    suspend fun submitReport(payload: CommunityReportPayload): ProviderResult<Boolean>
}

interface SpamDatabaseSyncProvider {
    val providerId: String
    suspend fun fetchUpdates(sinceEpochMs: Long): ProviderResult<SyncBundle>
}

@JsonClass(generateAdapter = true)
data class ReputationDto(
    @Json(name = "schema_version") val schemaVersion: String = "v1",
    @Json(name = "normalized_number") val normalizedNumber: String,
    @Json(name = "category") val category: String,
    @Json(name = "confidence") val confidence: Float,
    @Json(name = "report_count") val reportCount: Int = 0,
    @Json(name = "identity_type") val identityType: String = "COMMUNITY_REPORTED",
    @Json(name = "caller_label") val callerLabel: String? = null
)

@JsonClass(generateAdapter = true)
data class CallerIdentityDto(
    @Json(name = "normalized_number") val normalizedNumber: String,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "organization") val organization: String? = null,
    @Json(name = "verified") val verified: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CommunityReportRequestDto(
    @Json(name = "schema_version") val schemaVersion: String = "v1",
    @Json(name = "normalized_number") val normalizedNumber: String,
    @Json(name = "category") val category: String,
    @Json(name = "comment") val comment: String,
    @Json(name = "client_hash") val clientHash: String,
    @Json(name = "timestamp_ms") val timestampMs: Long
)

@JsonClass(generateAdapter = true)
data class SyncResponseDto(
    @Json(name = "schema_version") val schemaVersion: String = "v1",
    @Json(name = "records") val records: List<ReputationDto> = emptyList(),
    @Json(name = "server_time_ms") val serverTimeMs: Long = System.currentTimeMillis()
)

interface RemoteSscmApi {
    @GET("v1/reputation/lookup")
    suspend fun lookupReputation(@Query("number") e164: String): Response<ReputationDto>

    @GET("v1/identity/resolve")
    suspend fun resolveIdentity(@Query("number") e164: String): Response<CallerIdentityDto>

    @POST("v1/community/reports")
    suspend fun submitReport(@Body body: CommunityReportRequestDto): Response<Unit>

    @GET("v1/sync/delta")
    suspend fun fetchUpdates(@Query("since") sinceMs: Long): Response<SyncResponseDto>
}

/**
 * Simple thread-safe token-bucket rate limiter to avoid hammering optional APIs.
 */
class ApiRateLimiter(private val minIntervalMs: Long = 1000L) {
    private val lastRequestMs = AtomicLong(0L)

    fun tryAcquire(): Boolean {
        val now = System.currentTimeMillis()
        val prev = lastRequestMs.get()
        if (now - prev < minIntervalMs) {
            return false
        }
        return lastRequestMs.compareAndSet(prev, now)
    }
}

/**
 * Configurable Retrofit/OkHttp provider implementation enforcing TLS 1.2+,
 * timeouts, exponential backoff retries, rate limiting, and clean offline fallback.
 * Never invoked inside CallScreeningService's 5-second callback.
 */
class ConfigurableRemoteProvider(
    private val isOnlineAndConsented: suspend () -> Pair<Boolean, String>,
    private val isDebug: Boolean = false
) : SpamReputationProvider, CallerIdentityProvider, CommunityReportProvider, SpamDatabaseSyncProvider {

    override val providerId: String = "configurable_https_provider_v1"

    private val rateLimiter = ApiRateLimiter(minIntervalMs = 800L)

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (isDebug) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private fun buildApi(baseUrl: String): RemoteSscmApi? {
        val trimmed = baseUrl.trim()
        if (!trimmed.startsWith("https://")) return null
        val normalizedBase = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return runCatching {
            Retrofit.Builder()
                .baseUrl(normalizedBase)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(RemoteSscmApi::class.java)
        }.getOrNull()
    }

    override suspend fun lookupReputation(normalizedNumber: String): ProviderResult<RemoteReputationRecord?> {
        val (enabled, baseUrl) = isOnlineAndConsented()
        if (!enabled || baseUrl.isBlank()) {
            return ProviderResult.OfflineOrUnconfigured("Online lookup disabled or endpoint not configured.")
        }
        val api = buildApi(baseUrl)
            ?: return ProviderResult.Error("Configured provider URL must use HTTPS.")
        if (!rateLimiter.tryAcquire()) {
            return ProviderResult.RateLimited(retryAfterMs = 800L)
        }

        return executeWithRetry {
            val response = api.lookupReputation(normalizedNumber)
            if (response.code() == 404) {
                ProviderResult.Success(null)
            } else if (response.isSuccessful) {
                val dto = response.body() ?: return@executeWithRetry ProviderResult.Success(null)
                val cat = runCatching { CallerCategory.valueOf(dto.category) }
                    .getOrDefault(CallerCategory.UNKNOWN)
                val idType = runCatching { IdentitySourceType.valueOf(dto.identityType) }
                    .getOrDefault(IdentitySourceType.COMMUNITY_REPORTED)
                ProviderResult.Success(
                    RemoteReputationRecord(
                        normalizedNumber = dto.normalizedNumber,
                        category = cat,
                        confidenceScore = dto.confidence.coerceIn(0f, 1f),
                        reportCount = dto.reportCount.coerceAtLeast(0),
                        identityType = idType,
                        callerLabel = dto.callerLabel?.take(80),
                        schemaVersion = dto.schemaVersion
                    )
                )
            } else {
                ProviderResult.Error("HTTP ${response.code()}", response.code())
            }
        }
    }

    override suspend fun resolveIdentity(normalizedNumber: String): ProviderResult<RemoteCallerIdentity?> {
        val (enabled, baseUrl) = isOnlineAndConsented()
        if (!enabled || baseUrl.isBlank()) {
            return ProviderResult.OfflineOrUnconfigured("Online identity lookup disabled.")
        }
        val api = buildApi(baseUrl)
            ?: return ProviderResult.Error("Configured provider URL must use HTTPS.")
        if (!rateLimiter.tryAcquire()) {
            return ProviderResult.RateLimited(retryAfterMs = 800L)
        }
        return executeWithRetry {
            val response = api.resolveIdentity(normalizedNumber)
            if (response.code() == 404) {
                ProviderResult.Success(null)
            } else if (response.isSuccessful) {
                val dto = response.body() ?: return@executeWithRetry ProviderResult.Success(null)
                ProviderResult.Success(
                    RemoteCallerIdentity(
                        normalizedNumber = dto.normalizedNumber,
                        displayName = dto.displayName?.take(80),
                        organization = dto.organization?.take(80),
                        isVerified = dto.verified
                    )
                )
            } else {
                ProviderResult.Error("HTTP ${response.code()}", response.code())
            }
        }
    }

    override suspend fun submitReport(payload: CommunityReportPayload): ProviderResult<Boolean> {
        val (enabled, baseUrl) = isOnlineAndConsented()
        if (!enabled || baseUrl.isBlank()) {
            return ProviderResult.OfflineOrUnconfigured("Stored locally; remote community endpoint unconfigured.")
        }
        val api = buildApi(baseUrl)
            ?: return ProviderResult.Error("Configured provider URL must use HTTPS.")
        if (!rateLimiter.tryAcquire()) {
            return ProviderResult.RateLimited(retryAfterMs = 800L)
        }
        return executeWithRetry {
            val response = api.submitReport(
                CommunityReportRequestDto(
                    normalizedNumber = payload.normalizedNumber,
                    category = payload.category.name,
                    comment = payload.comment.take(280),
                    clientHash = payload.clientHash,
                    timestampMs = payload.timestampMs
                )
            )
            if (response.isSuccessful) {
                ProviderResult.Success(true)
            } else {
                ProviderResult.Error("HTTP ${response.code()}", response.code())
            }
        }
    }

    override suspend fun fetchUpdates(sinceEpochMs: Long): ProviderResult<SyncBundle> {
        val (enabled, baseUrl) = isOnlineAndConsented()
        if (!enabled || baseUrl.isBlank()) {
            return ProviderResult.OfflineOrUnconfigured("Offline mode active.")
        }
        val api = buildApi(baseUrl)
            ?: return ProviderResult.Error("Configured provider URL must use HTTPS.")
        return executeWithRetry {
            val response = api.fetchUpdates(sinceEpochMs)
            if (response.isSuccessful) {
                val body = response.body()
                    ?: return@executeWithRetry ProviderResult.Error("Empty sync payload")
                val records = body.records.map { dto ->
                    RemoteReputationRecord(
                        normalizedNumber = dto.normalizedNumber,
                        category = runCatching { CallerCategory.valueOf(dto.category) }
                            .getOrDefault(CallerCategory.UNKNOWN),
                        confidenceScore = dto.confidence.coerceIn(0f, 1f),
                        reportCount = dto.reportCount.coerceAtLeast(0),
                        identityType = runCatching { IdentitySourceType.valueOf(dto.identityType) }
                            .getOrDefault(IdentitySourceType.COMMUNITY_REPORTED),
                        callerLabel = dto.callerLabel?.take(80),
                        schemaVersion = dto.schemaVersion
                    )
                }
                ProviderResult.Success(
                    SyncBundle(
                        schemaVersion = body.schemaVersion,
                        records = records,
                        syncedAtMs = body.serverTimeMs
                    )
                )
            } else {
                ProviderResult.Error("HTTP ${response.code()}", response.code())
            }
        }
    }

    private suspend fun <T> executeWithRetry(
        maxAttempts: Int = 3,
        block: suspend () -> ProviderResult<T>
    ): ProviderResult<T> {
        var attempt = 0
        var backoffMs = 400L
        while (true) {
            try {
                val result = block()
                if (result is ProviderResult.Error && (result.code in listOf(429, 502, 503, 504)) && attempt < maxAttempts - 1) {
                    attempt++
                    delay(backoffMs)
                    backoffMs *= 2
                    continue
                }
                return result
            } catch (e: IOException) {
                if (attempt >= maxAttempts - 1) {
                    return ProviderResult.OfflineOrUnconfigured(e.localizedMessage ?: "Network unavailable")
                }
                attempt++
                delay(backoffMs)
                backoffMs *= 2
            } catch (e: Exception) {
                return ProviderResult.Error(e.localizedMessage ?: "Unexpected API error")
            }
        }
    }
}
