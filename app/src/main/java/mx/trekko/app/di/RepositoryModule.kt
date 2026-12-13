package mx.trekko.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton
import mx.trekko.app.BuildConfig
import mx.trekko.app.auth.firebase.FirebaseAuthRepository
import mx.trekko.app.auth.firebase.FirebaseUserRepository
import mx.trekko.app.auth.local.LocalAuthRepository
import mx.trekko.app.data.fake.FakeCatalogRepository
import mx.trekko.app.data.fake.FakeUserRepository
import mx.trekko.app.data.local.LocalItineraryRepository
import mx.trekko.app.data.remote.FirestoreCatalogRepository
import mx.trekko.app.data.repository.AuthRepository
import mx.trekko.app.data.repository.CatalogRepository
import mx.trekko.app.data.repository.ItineraryRepository
import mx.trekko.app.data.repository.UserRepository

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(
        local: LocalAuthRepository,
        firebase: Provider<FirebaseAuthRepository>
    ): AuthRepository =
        if (BuildConfig.USE_FAKE_DATA) local else firebase.get()

    @Provides
    @Singleton
    fun provideUserRepository(
        fake: FakeUserRepository,
        firebase: Provider<FirebaseUserRepository>
    ): UserRepository =
        if (BuildConfig.USE_FAKE_DATA) fake else firebase.get()

    @Provides
    @Singleton
    fun provideCatalogRepository(
        fake: FakeCatalogRepository,
        firestore: Provider<FirestoreCatalogRepository>
    ): CatalogRepository =
        if (BuildConfig.USE_FAKE_DATA) fake else firestore.get()

    @Provides
    @Singleton
    fun provideItineraryRepository(
        local: LocalItineraryRepository
    ): ItineraryRepository = local
}