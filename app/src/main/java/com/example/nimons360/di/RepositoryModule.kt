package com.example.nimons360.di

import com.example.nimons360.data.repository.AuthRepository
import com.example.nimons360.data.repository.CompassRepository
import com.example.nimons360.data.repository.DeviceStatusRepository
import com.example.nimons360.data.repository.FavoriteLocationRepository
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.repository.IFavoriteLocationRepository
import com.example.nimons360.data.repository.ILiveTrackingRepository
import com.example.nimons360.data.repository.ILocationRepository
import com.example.nimons360.data.repository.LocationRepository
import com.example.nimons360.data.repository.LiveTrackingRepository
import com.example.nimons360.data.repository.FamilyDetailRepository
import com.example.nimons360.data.repository.FamiliesRepository
import com.example.nimons360.data.repository.IAuthRepository
import com.example.nimons360.data.repository.IFamilyDetailRepository
import com.example.nimons360.data.repository.IFamiliesRepository
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.ProfileRepository
import com.example.nimons360.data.repository.INotificationRepository
import com.example.nimons360.data.repository.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepository): IAuthRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: LocationRepository): ILocationRepository

    @Binds
    @Singleton
    abstract fun bindCompassRepository(impl: CompassRepository): ICompassRepository

    @Binds
    @Singleton
    abstract fun bindDeviceStatusRepository(impl: DeviceStatusRepository): IDeviceStatusRepository

    @Binds
    @Singleton
    abstract fun bindLiveTrackingRepository(impl: LiveTrackingRepository): ILiveTrackingRepository

    @Binds
    @Singleton
    abstract fun bindFamiliesRepository(impl: FamiliesRepository): IFamiliesRepository

    @Binds
    @Singleton
    abstract fun bindFamilyDetailRepository(impl: FamilyDetailRepository): IFamilyDetailRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepository): IProfileRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteLocationRepository(impl: FavoriteLocationRepository): IFavoriteLocationRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepository): INotificationRepository
}
