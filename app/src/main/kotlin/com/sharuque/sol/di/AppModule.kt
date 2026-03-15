package com.sharuque.sol.di

import android.content.Context
import com.sharuque.sol.memory.SolDatabase
import com.sharuque.sol.memory.dao.EpisodeDao
import com.sharuque.sol.memory.dao.FactDao
import com.sharuque.sol.memory.dao.HabitDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideSolDatabase(@ApplicationContext context: Context): SolDatabase {
        return SolDatabase.create(context)
    }

    @Provides
    fun provideEpisodeDao(db: SolDatabase): EpisodeDao = db.episodeDao()

    @Provides
    fun provideFactDao(db: SolDatabase): FactDao = db.factDao()

    @Provides
    fun provideHabitDao(db: SolDatabase): HabitDao = db.habitDao()
}
