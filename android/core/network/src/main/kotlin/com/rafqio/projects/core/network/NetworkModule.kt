package com.rafqio.projects.core.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import javax.inject.Singleton

/** Where the API lives. The app provides it, per build type. */
data class ApiConfig(
    val baseUrl: String,
) {
    init {
        // Retrofit needs a trailing slash; check here so a bad value fails
        // with this message instead of deep in the first injection.
        requireNotNull(baseUrl.toHttpUrlOrNull()) { "API base URL is not a URL: $baseUrl" }
        require(baseUrl.endsWith("/")) { "API base URL must end with a slash: $baseUrl" }
    }
}

/** One OkHttp client and one Retrofit for the whole app. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun okHttpClient(auth: AuthInterceptor): OkHttpClient = createOkHttpClient(auth)

    @Provides
    @Singleton
    fun retrofit(
        config: ApiConfig,
        client: OkHttpClient,
    ): Retrofit = createRetrofit(config.baseUrl.toHttpUrl(), client)
}
