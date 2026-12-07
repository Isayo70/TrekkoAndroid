package mx.trekko.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ItineraryDao {
    @Query("SELECT * FROM itineraries ORDER BY creadoEn DESC")
    fun observeAll(): Flow<List<ItineraryEntity>>

    @Query("SELECT * FROM itineraries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ItineraryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(itinerary: ItineraryEntity)

    @Query("DELETE FROM itineraries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PoiCacheDao {
    @Query("SELECT * FROM pois_cache WHERE municipioId = :municipioId")
    suspend fun getByMunicipality(municipioId: String): List<PoiCacheEntity>

    @Query("SELECT * FROM pois_cache")
    suspend fun getAll(): List<PoiCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(pois: List<PoiCacheEntity>)
}