package mx.trekko.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await
import mx.trekko.app.auth.firebase.toAppError
import mx.trekko.app.data.model.Itinerary
import mx.trekko.app.data.model.Route

@Singleton
class FirestoreItineraryRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    suspend fun uploadItinerary(itinerary: Itinerary): Result<String> = try {
        val documentId = itinerary.id.ifBlank {
            "iti_${itinerary.userId}_${System.currentTimeMillis()}"
        }
        firestore.collection("itineraries")
            .document(documentId)
            .set(FirestoreMappers.itineraryToFirestoreMap(itinerary))
            .await()
        Result.success(documentId)
    } catch (t: Throwable) {
        Result.failure(t.toAppError())
    }

    suspend fun fetchUserItineraries(userId: String): Result<List<Itinerary>> = try {
        val docs = firestore.collection("itineraries")
            .whereEqualTo("userId", userId)
            .orderBy("actualizadoEn", Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.data?.let { FirestoreMappers.mapToItinerary(doc.id, it) }
            }
        Result.success(docs)
    } catch (t: Throwable) {
        Result.failure(t.toAppError())
    }

    suspend fun fetchPublishedRoutes(): Result<List<Route>> = try {
        val docs = firestore.collection("routes")
            .whereEqualTo("publicado", true)
            .orderBy("calificacion", Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.data?.let { FirestoreMappers.mapToRoute(doc.id, it) }
            }
        Result.success(docs)
    } catch (t: Throwable) {
        Result.failure(t.toAppError())
    }
}