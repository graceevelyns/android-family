package com.example.nimons360.di

import com.example.nimons360.data.repository.AuthRepository
import com.example.nimons360.data.repository.CompassRepository
import com.example.nimons360.data.repository.DeviceStatusRepository
import com.example.nimons360.data.repository.IAuthRepository
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.repository.ILocationRepository
import com.example.nimons360.data.repository.LocationRepository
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
}
