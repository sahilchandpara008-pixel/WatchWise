package com.watchwise.app.di

import android.content.Context
import androidx.room.Room
import com.watchwise.app.BuildConfig
import com.watchwise.app.data.catalog.CatalogRepository
import com.watchwise.app.data.catalog.DemoCatalogRepository
import com.watchwise.app.data.catalog.TmdbCatalogRepository
import com.watchwise.app.database.CacheDao
import com.watchwise.app.database.InteractionDao
import com.watchwise.app.database.WatchWiseDatabase
import com.watchwise.app.database.SearchHistoryDao
import com.watchwise.app.database.ShownRecommendationDao
import com.watchwise.app.database.WatchlistDao
import com.watchwise.app.network.TmdbApi
import com.watchwise.app.network.TmdbEndpoints
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun okHttp(): OkHttpClient {
        val key = BuildConfig.TMDB_API_KEY
        val proxyHost = TmdbEndpoints.proxyHost
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                if (proxyHost != null && request.url.host == proxyHost) {
                    return@addInterceptor chain.proceed(request.newBuilder().header("X-WatchWise", "1").build())
                }
                if (key.isBlank() || request.url.host != "api.themoviedb.org") {
                    return@addInterceptor chain.proceed(request)
                }
                // v4 read-access tokens are JWTs; v3 keys are short hex strings.
                val authed = if (key.startsWith("eyJ")) {
                    request.newBuilder().header("Authorization", "Bearer $key").build()
                } else {
                    val url = request.url.newBuilder().addQueryParameter("api_key", key).build()
                    request.newBuilder().url(url).build()
                }
                chain.proceed(authed)
            }
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
                }
            }
            .build()
    }

    @Provides
    @Singleton
    fun tmdbApi(client: OkHttpClient, json: Json): TmdbApi =
        Retrofit.Builder()
            .baseUrl(TmdbEndpoints.apiBase)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TmdbApi::class.java)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): WatchWiseDatabase =
        Room.databaseBuilder(context, WatchWiseDatabase::class.java, "watchwise.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun watchlistDao(db: WatchWiseDatabase): WatchlistDao = db.watchlistDao()
    @Provides fun interactionDao(db: WatchWiseDatabase): InteractionDao = db.interactionDao()
    @Provides fun searchHistoryDao(db: WatchWiseDatabase): SearchHistoryDao = db.searchHistoryDao()
    @Provides fun cacheDao(db: WatchWiseDatabase): CacheDao = db.cacheDao()
    @Provides fun shownDao(db: WatchWiseDatabase): ShownRecommendationDao = db.shownRecommendationDao()

    /** TMDB (through the proxy, or directly with a key), otherwise clearly labelled demo content. */
    @Provides
    @Singleton
    fun catalog(
        tmdb: Provider<TmdbCatalogRepository>,
        demo: Provider<DemoCatalogRepository>
    ): CatalogRepository =
        if (TmdbEndpoints.configured) tmdb.get() else demo.get()
}
