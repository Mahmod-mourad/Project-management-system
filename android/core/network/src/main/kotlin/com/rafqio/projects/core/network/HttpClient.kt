package com.rafqio.projects.core.network

import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

private const val CONNECT_TIMEOUT_SECONDS = 15L

// The prod server sleeps on the free tier and can take most of a minute to
// answer its first call. A shorter read timeout would fail every cold start.
private const val READ_TIMEOUT_SECONDS = 60L
private const val WRITE_TIMEOUT_SECONDS = 30L

// The server may add fields at any time; an installed app must not break.
private val json = Json { ignoreUnknownKeys = true }

/**
 * A new OkHttp client, with its own connection pool. Call it once and share
 * the result: every Retrofit service, and any client from its newBuilder().
 */
fun createOkHttpClient(vararg interceptors: Interceptor): OkHttpClient =
    OkHttpClient
        .Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .apply { interceptors.forEach(::addInterceptor) }
        .build()

/** Retrofit over [client], reading JSON with kotlinx.serialization. */
fun createRetrofit(
    baseUrl: HttpUrl,
    client: OkHttpClient,
): Retrofit =
    Retrofit
        .Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
