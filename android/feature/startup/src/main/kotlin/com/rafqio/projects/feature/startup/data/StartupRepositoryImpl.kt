package com.rafqio.projects.feature.startup.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.startup.domain.StartupRepository
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import javax.inject.Inject
import kotlin.io.encoding.Base64

internal class StartupRepositoryImpl
    @Inject
    constructor(
        private val api: StartupApi,
    ) : StartupRepository {
        override suspend fun minimumVersionCode(): Result<Long, AppError> =
            apiCall { api.appConfig() }.map { it.android.minSupportedVersionCode }

        override suspend fun newToken(): Result<String, AppError> = apiCall { api.refresh() }.map { it.accessToken }

        // Read only to decide when to ask for a new one. Whether the token is
        // good is the server's call, so nothing here checks its signature.
        override fun issuedAtMillis(token: String): Long? {
            val payload = token.split('.').getOrNull(1) ?: return null
            return try {
                val bytes = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(payload)
                val claims = Json.parseToJsonElement(bytes.decodeToString()) as? JsonObject
                (claims?.get("iat") as? JsonPrimitive)?.longOrNull?.times(MILLIS_PER_SECOND)
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private companion object {
            const val MILLIS_PER_SECOND = 1_000L
        }
    }
