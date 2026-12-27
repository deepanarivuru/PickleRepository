package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.PickleProduct
import com.example.data.model.StarterCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PickleRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val collectionPath = "pickles"

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun observePickles(): Flow<List<PickleProduct>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collectionPath)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PickleProduct::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<PickleProduct> { it.featured }
                            .thenBy { it.name.lowercase() }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    suspend fun addPickle(product: PickleProduct): Result<String> {
        var docPath = collectionPath
        return try {
            requireUserId()
            validateProduct(product)
            val docRef = if (product.id.isNotBlank() && product.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                db.collection(collectionPath).document(product.id)
            } else {
                db.collection(collectionPath).document()
            }
            docPath = docRef.path
            val payload = mapOf(
                "name" to product.name.trim(),
                "category" to product.category,
                "description" to product.description.trim(),
                "spiceLevel" to product.spiceLevel,
                "imageKey" to product.imageKey,
                "price250g" to product.price250g,
                "price500g" to product.price500g,
                "price1kg" to product.price1kg,
                "stockQty" to product.stockQty,
                "shelfLifeDays" to product.shelfLifeDays,
                "oilType" to product.oilType.trim(),
                "featured" to product.featured,
                "available" to product.available,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePickle(product: PickleProduct): Result<Unit> {
        var docPath = "$collectionPath/${product.id}"
        return try {
            requireUserId()
            require(product.id.isNotBlank()) { "Pickle ID is required for update." }
            validateProduct(product)
            val docRef = db.collection(collectionPath).document(product.id)
            docPath = docRef.path
            val updates = mapOf(
                "name" to product.name.trim(),
                "category" to product.category,
                "description" to product.description.trim(),
                "spiceLevel" to product.spiceLevel,
                "imageKey" to product.imageKey,
                "price250g" to product.price250g,
                "price500g" to product.price500g,
                "price1kg" to product.price1kg,
                "stockQty" to product.stockQty,
                "shelfLifeDays" to product.shelfLifeDays,
                "oilType" to product.oilType.trim(),
                "featured" to product.featured,
                "available" to product.available,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(pickleId: String, newStockQty: Long): Result<Unit> {
        val docPath = "$collectionPath/$pickleId"
        return try {
            requireUserId()
            require(pickleId.isNotBlank()) { "Invalid pickle ID." }
            val safeStock = newStockQty.coerceIn(0L, 100000L)
            db.collection(collectionPath).document(pickleId).update(
                mapOf(
                    "stockQty" to safeStock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(pickleId: String, available: Boolean): Result<Unit> {
        val docPath = "$collectionPath/$pickleId"
        return try {
            requireUserId()
            db.collection(collectionPath).document(pickleId).update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePickle(pickleId: String): Result<Unit> {
        val docPath = "$collectionPath/$pickleId"
        return try {
            requireUserId()
            db.collection(collectionPath).document(pickleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Int> {
        return try {
            requireUserId()
            val batch = db.batch()
            val items = StarterCatalog.items()
            items.forEach { product ->
                val ref = db.collection(collectionPath).document(product.id)
                batch.set(
                    ref,
                    mapOf(
                        "name" to product.name,
                        "category" to product.category,
                        "description" to product.description,
                        "spiceLevel" to product.spiceLevel,
                        "imageKey" to product.imageKey,
                        "price250g" to product.price250g,
                        "price500g" to product.price500g,
                        "price1kg" to product.price1kg,
                        "stockQty" to product.stockQty,
                        "shelfLifeDays" to product.shelfLifeDays,
                        "oilType" to product.oilType,
                        "featured" to product.featured,
                        "available" to product.available,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, collectionPath)
            Result.failure(e)
        }
    }

    private fun validateProduct(product: PickleProduct) {
        require(product.name.trim().length in 2..80) { "Name must be 2–80 characters." }
        require(product.description.trim().length in 1..600) { "Description must be 1–600 characters." }
        require(product.category in listOf("veg", "non_veg")) { "Invalid category." }
        require(product.spiceLevel in listOf("mild", "medium", "fiery")) { "Invalid spice level." }
        require(product.price250g in 1..50000) { "250g price must be ₹1–₹50,000." }
        require(product.price500g in 1..100000) { "500g price must be ₹1–₹100,000." }
        require(product.price1kg in 1..200000) { "1kg price must be ₹1–₹200,000." }
        require(product.stockQty in 0..100000) { "Stock must be 0 or greater." }
        require(product.shelfLifeDays in 1..730) { "Shelf life must be 1–730 days." }
        require(product.oilType.trim().length in 2..80) { "Oil type must be 2–80 characters." }
    }
}
