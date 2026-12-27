package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CartItem
import com.example.data.model.CustomerOrder
import com.example.data.model.FREE_DELIVERY_THRESHOLD_INR
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PickleProduct
import com.example.data.model.STANDARD_DELIVERY_FEE_INR
import com.example.data.model.UserProfile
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

class OrderRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val ordersPath = "orders"
    private val usersPath = "users"
    private val picklesPath = "pickles"

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun observeMyOrders(customerId: String): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId()
        require(customerId == uid) { "Cannot observe another customer's orders." }
        emitAll(
            db.collection(ordersPath)
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, ordersPath)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(ordersPath)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, ordersPath)
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        customerName: String,
        phone: String,
        deliveryAddress: String,
        notes: String,
        cartItems: List<CartItem>
    ): Result<String> {
        var docPath = ordersPath
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: "$uid@google.local"
            val trimmedName = customerName.trim()
            val cleanPhone = phone.filter { it.isDigit() || it == '+' }.trim()
            val trimmedAddress = deliveryAddress.trim()
            val trimmedNotes = notes.trim()

            require(trimmedName.length in 2..80) { "Please enter your full name (2–80 chars)." }
            require(cleanPhone.length in 10..15) { "Please enter a valid 10-digit phone number." }
            require(trimmedAddress.length in 8..300) { "Please enter a complete delivery address." }
            require(trimmedNotes.length <= 200) { "Delivery note must be under 200 characters." }
            require(cartItems.isNotEmpty() && cartItems.size <= 20) { "Your cart must contain 1–20 items." }

            val lineItems = cartItems.map { cart ->
                OrderLineItem(
                    pickleId = cart.pickle.id,
                    pickleName = cart.pickle.name,
                    category = cart.pickle.category,
                    weightGrams = cart.weightGrams.toLong(),
                    unitPriceInr = cart.unitPriceInr.toLong(),
                    quantity = cart.quantity.toLong()
                )
            }
            val subtotal = lineItems.sumOf { it.unitPriceInr * it.quantity }
            val deliveryFee = if (subtotal >= FREE_DELIVERY_THRESHOLD_INR) 0L else STANDARD_DELIVERY_FEE_INR.toLong()
            val total = subtotal + deliveryFee

            val docRef = db.collection(ordersPath).document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "customerId" to uid,
                "customerEmail" to email,
                "customerName" to trimmedName,
                "phone" to cleanPhone,
                "deliveryAddress" to trimmedAddress,
                "notes" to trimmedNotes.takeIf { it.isNotEmpty() },
                "items" to lineItems.map { it.toMap() },
                "subtotalInr" to subtotal,
                "deliveryFeeInr" to deliveryFee,
                "totalInr" to total,
                "status" to OrderStatus.PLACED.wireValue,
                "paymentMethod" to "cod_upi",
                "stockDeducted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            saveUserProfile(
                displayName = trimmedName,
                phone = cleanPhone,
                defaultAddress = trimmedAddress
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val docPath = "$ordersPath/$orderId"
        return try {
            requireUserId()
            db.collection(ordersPath).document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.wireValue,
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

    suspend fun updateOrderStatus(
        order: CustomerOrder,
        newStatus: OrderStatus,
        currentCatalog: List<PickleProduct>
    ): Result<Unit> {
        val docPath = "$ordersPath/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Invalid order ID." }

            val shouldDeductStock = !order.stockDeducted &&
                (newStatus == OrderStatus.PACKING || newStatus == OrderStatus.OUT_FOR_DELIVERY || newStatus == OrderStatus.DELIVERED)

            val batch = db.batch()
            val orderRef = db.collection(ordersPath).document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus.wireValue,
                    "stockDeducted" to (order.stockDeducted || shouldDeductStock),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (shouldDeductStock) {
                val catalogMap = currentCatalog.associateBy { it.id }
                val qtyByPickle = order.items.groupBy { it.pickleId }
                    .mapValues { (_, list) -> list.sumOf { it.quantity } }

                qtyByPickle.forEach { (pickleId, orderedQty) ->
                    val existing = catalogMap[pickleId]
                    if (existing != null) {
                        val updatedQty = (existing.stockQty - orderedQty).coerceAtLeast(0L)
                        batch.update(
                            db.collection(picklesPath).document(pickleId),
                            mapOf(
                                "stockQty" to updatedQty,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun getSavedUserProfile(): UserProfile? {
        val uid = auth.currentUser?.uid ?: return null
        val docPath = "$usersPath/$uid"
        return try {
            val snap = db.collection(usersPath).document(uid).get().await()
            if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            null
        }
    }

    suspend fun saveUserProfile(
        displayName: String,
        phone: String?,
        defaultAddress: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val docPath = "$usersPath/$uid"
        return try {
            val email = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: "$uid@google.local"
            val docRef = db.collection(usersPath).document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to displayName.trim().take(80),
                    "email" to email,
                    "phone" to phone?.trim()?.take(15)?.takeIf { it.isNotEmpty() },
                    "defaultAddress" to defaultAddress?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80).ifEmpty { "Deepa Pickles Customer" },
                    "email" to email,
                    "phone" to phone?.trim()?.take(15)?.takeIf { it.isNotEmpty() },
                    "defaultAddress" to defaultAddress?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkAdminMarker(uid: String): Boolean {
        val docPath = "admins/$uid"
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}
