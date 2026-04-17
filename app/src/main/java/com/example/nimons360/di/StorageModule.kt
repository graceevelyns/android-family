package com.example.nimons360.di

import android.content.Context
import androidx.room.Room
import com.example.nimons360.data.local.AppDatabase
import com.example.nimons360.data.local.PinnedFamilyDao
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "nimons360.db"
        ).build()
    }

    @Provides
    @Singleton
    fun providePinnedFamilyDao(appDatabase: AppDatabase): PinnedFamilyDao {
        return appDatabase.pinnedFamilyDao()
    }
}
