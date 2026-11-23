package com.example.di

import android.content.Context
import com.example.data.local.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Application-wide singletons (master spec §32/§33). Replaces manual
 * `AppDatabase.getInstance(...)` instantiation at call sites with an explicit,
 * testable dependency graph. ViewModel-scoped collaborators (GeminiC1Service,
 * DiagnosticController) stay inside MainViewModel because they close over
 * per-learner ViewModel state and are not true singletons.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)
}
