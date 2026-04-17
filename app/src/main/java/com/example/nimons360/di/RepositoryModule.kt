package com.example.nimons360.di

import com.example.nimons360.data.repository.AuthRepository
import com.example.nimons360.data.repository.FamilyDetailRepository
import com.example.nimons360.data.repository.FamiliesRepository
import com.example.nimons360.data.repository.IAuthRepository
import com.example.nimons360.data.repository.IFamilyDetailRepository
import com.example.nimons360.data.repository.IFamiliesRepository
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.ProfileRepository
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
    abstract fun bindFamiliesRepository(impl: FamiliesRepository): IFamiliesRepository

    @Binds
    @Singleton
    abstract fun bindFamilyDetailRepository(impl: FamilyDetailRepository): IFamilyDetailRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepository): IProfileRepository
}
