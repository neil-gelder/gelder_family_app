package com.gelder.familyapp.data

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    val section: String = "",
    val bought: Boolean = false,
    val order: Long = 0,
    val addedBy: String? = null,
)

/**
 * Shared shopping list stored in Firestore at families/{familyId}/shoppingItems.
 * Every signed-in family member sees changes live.
 */
class ShoppingRepository(familyId: String = FAMILY_ID) {
    private val items = Firebase.firestore
        .collection("families").document(familyId)
        .collection("shoppingItems")

    fun observeItems(): Flow<List<ShoppingItem>> = callbackFlow {
        val reg = items.orderBy("order", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents.orEmpty().map { d ->
                    ShoppingItem(
                        id = d.id,
                        name = d.getString("name").orEmpty(),
                        section = d.getString("section").orEmpty(),
                        bought = d.getBoolean("bought") ?: false,
                        order = d.getLong("order") ?: 0,
                        addedBy = d.getString("addedBy"),
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun add(name: String, section: String, addedBy: String?) {
        items.add(
            mapOf(
                "name" to name.trim(),
                "section" to section,
                "bought" to true, // new items start unticked (ticked = !bought)
                "order" to System.currentTimeMillis(),
                "addedBy" to addedBy,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun setBought(id: String, bought: Boolean) {
        items.document(id).update("bought", bought).await()
    }

    suspend fun delete(id: String) {
        items.document(id).delete().await()
    }

    /** Untick everything, ready for the next shop. */
    suspend fun resetBought(current: List<ShoppingItem>) {
        val batch = Firebase.firestore.batch()
        current.filter { it.bought }.forEach { batch.update(items.document(it.id), "bought", false) }
        batch.commit().await()
    }

    /** Remove every ticked item. */
    suspend fun clearBought(current: List<ShoppingItem>) {
        val batch = Firebase.firestore.batch()
        current.filter { it.bought }.forEach { batch.delete(items.document(it.id)) }
        batch.commit().await()
    }

    /** Fill an empty list with the starter items, once. */
    suspend fun seedIfEmpty() {
        if (!items.limit(1).get().await().isEmpty) return
        val batch = Firebase.firestore.batch()
        var order = 0L
        ShoppingSeed.items.forEach { (section, names) ->
            names.forEach { name ->
                batch.set(
                    items.document(),
                    mapOf("name" to name, "section" to section, "bought" to false, "order" to order++),
                )
            }
        }
        batch.commit().await()
    }

    /**
     * Move stored items from renamed sections to their current name. Safe to run on every
     * start: once nothing matches the old name it is a no-op.
     */
    suspend fun migrateRenamedSections() {
        RENAMED_SECTIONS.forEach { (old, new) ->
            val stale = items.whereEqualTo("section", old).get().await()
            if (stale.isEmpty) return@forEach
            val batch = Firebase.firestore.batch()
            stale.documents.forEach { batch.update(it.reference, "section", new) }
            batch.commit().await()
        }
    }

    companion object {
        const val FAMILY_ID = "gelder"

        /** Old section name -> current name. Add an entry whenever a section is renamed. */
        private val RENAMED_SECTIONS = mapOf("Meat/Additional" to "Meat")
    }
}
