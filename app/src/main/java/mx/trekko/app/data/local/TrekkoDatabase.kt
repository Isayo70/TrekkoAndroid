package mx.trekko.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [ItineraryEntity::class, PoiCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TrekkoDatabase : RoomDatabase() {
    abstract fun itineraryDao(): ItineraryDao
    abstract fun poiCacheDao(): PoiCacheDao
}

@Module
@InstallIn(SingletonComponent::class)
object LocalDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): TrekkoDatabase = Room.databaseBuilder(
        context,
        TrekkoDatabase::class.java,
        "trekko_offline.db"
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    @Provides
    fun provideItineraryDao(db: TrekkoDatabase): ItineraryDao = db.itineraryDao()

    @Provides
    fun providePoiCacheDao(db: TrekkoDatabase): PoiCacheDao = db.poiCacheDao()
}