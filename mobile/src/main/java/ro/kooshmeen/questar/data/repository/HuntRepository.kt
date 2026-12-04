package ro.kooshmeen.questar.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import ro.kooshmeen.questar.data.model.Hint
import ro.kooshmeen.questar.data.model.TreasureHunt

/** The UI never touches Firestore directly, only through this class. */
class HuntRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val huntsCollection = firestore.collection("hunts")

    fun observeHunts(): Flow<List<TreasureHunt>> = callbackFlow {
        val registration = huntsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else {
                val hunts = mutableListOf<TreasureHunt>()
                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val hunt = document.toHunt()
                        if (hunt != null) hunts.add(hunt)
                    }
                }
                trySend(hunts)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun getHunt(huntId: String): TreasureHunt? {
        return huntsCollection.document(huntId).get().await().toHunt()
    }

    suspend fun saveHunt(hunt: TreasureHunt): String {
        val id = if (hunt.id.isBlank()) huntsCollection.document().id else hunt.id
        huntsCollection.document(id).set(hunt.toFirestoreMap()).await()
        return id
    }

    suspend fun deleteHunt(huntId: String) {
        huntsCollection.document(huntId).delete().await()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toHunt(): TreasureHunt? {
        if (!exists()) return null
        val name = getString("name") ?: return null
        val isOrdered = getBoolean("isOrdered") ?: true
        @Suppress("UNCHECKED_CAST")
        val rawHints = get("hints") as? List<Map<String, Any?>> ?: emptyList()
        val hints = mutableListOf<Hint>()
        for (rawHint in rawHints) {
            hints.add(
                Hint(
                    id = rawHint["id"] as? String ?: "",
                    lat = (rawHint["lat"] as? Number)?.toDouble() ?: 0.0,
                    lng = (rawHint["lng"] as? Number)?.toDouble() ?: 0.0,
                    text = rawHint["text"] as? String ?: "",
                    arAnchorId = rawHint["arAnchorId"] as? String
                )
            )
        }
        return TreasureHunt(id = id, name = name, isOrdered = isOrdered, hints = hints)
    }

    private fun TreasureHunt.toFirestoreMap(): Map<String, Any?> {
        val hintMaps = mutableListOf<Map<String, Any?>>()
        for (hint in hints) {
            hintMaps.add(
                mapOf(
                    "id" to hint.id,
                    "lat" to hint.lat,
                    "lng" to hint.lng,
                    "text" to hint.text,
                    "arAnchorId" to hint.arAnchorId
                )
            )
        }
        return mapOf(
            "name" to name,
            "isOrdered" to isOrdered,
            "hints" to hintMaps
        )
    }
}
