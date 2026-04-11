package com.example.nimons360.di

import android.content.Context
import androidx.room.RoomDatabase
import com.example.nimons360.data.storage.DataStoreManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideDataStoreManager(@ApplicationContext context: Context): DataStoreManager {
        return DataStoreManager(context)
    }

    @Provides
    @Singleton
    fun provideRoomDatabase(): RoomDatabase {
        // TODO: Build and return Room database instance.
        TODO("Provide RoomDatabase instance")
    }
}

