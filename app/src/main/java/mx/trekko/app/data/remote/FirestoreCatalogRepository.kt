package mx.trekko.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mx.trekko.app.auth.firebase.toAppError
import mx.trekko.app.common.AppError
import mx.trekko.app.data.model.Category
import mx.trekko.app.data.model.Municipality
import mx.trekko.app.data.model.Poi
import mx.trekko.app.data.repository.CatalogFilters
import mx.trekko.app.data.repository.CatalogRepository

@Singleton
class FirestoreCatalogRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : CatalogRepository {

    override fun observePois(filters: CatalogFilters): Flow<List<Poi>> = callbackFlow {
        var query: Query = firestore.collection("pois")
            .whereEqualTo("publicado", true)

        if (!filters.municipioId.isNullOrBlank()) {
            query = query.whereEqualTo("municipioId", filters.municipioId)
        }
        if (!filters.categoriaId.isNullOrBlank()) {
            query = query.whereEqualTo("categoriaId", filters.categoriaId)
        }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error.toAppError())
                return@addSnapshotListener
            }
            val pois = snapshot?.documents
                ?.mapNotNull { doc ->
                    doc.data?.let { FirestoreMappers.mapToPoi(doc.id, it) }
                }
                ?.filter { FirestoreMappers.matchesCatalogFilters(it, filters) }
                ?.sortedBy { it.nombre.lowercase() }
                ?: emptyList()

            trySend(pois)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun getPoi(id: String): Result<Poi> = try {
        val snapshot = firestore.collection("pois").document(id).get().await()
        val data = snapshot.data
        if (!snapshot.exists() || data == null) {
            Result.failure(AppError.NotFound())
        } else {
            val poi = FirestoreMappers.mapToPoi(snapshot.id, data)
            if (poi.publicado) Result.success(poi) else Result.failure(AppError.NotFound())
        }
    } catch (t: Throwable) {
        Result.failure(t.toAppError())
    }

    override suspend fun getCategories(): List<Category> = try {
        firestore.collection("categories")
            .whereEqualTo("activo", true)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.data?.let { FirestoreMappers.mapToCategory(doc.id, it) }
            }
            .sortedBy { it.orden }
    } catch (_: Throwable) {
        emptyList()
    }

    override suspend fun getMunicipalities(): List<Municipality> = try {
        firestore.collection("municipalities")
            .whereEqualTo("activo", true)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.data?.let { FirestoreMappers.mapToMunicipality(doc.id, it) }
            }
            .sortedBy { it.orden }
    } catch (_: Throwable) {
        emptyList()
    }
}