package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DEFAULT_PAYMENT_NOTE
import com.example.data.model.DEFAULT_PRICE_BDT
import com.example.data.model.PaymentConfig
import com.example.data.model.PurchaseMethod
import com.example.data.model.PurchaseRequest
import com.example.data.model.PurchaseStatus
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

class KeyLinkRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী Google দিয়ে সাইন ইন করা নেই।")

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun observePaymentConfig(): Flow<PaymentConfig> = flow {
        val uid = requireUserId()
        val path = "config/payment"
        emitAll(
            db.collection("config").document("payment")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        PaymentConfig(
                            priceBdt = DEFAULT_PRICE_BDT.toLong(),
                            bkashNumber = "",
                            nagadNumber = "",
                            adminEmail = BOOTSTRAP_ADMIN_EMAIL,
                            paymentNote = DEFAULT_PAYMENT_NOTE
                        )
                    } else {
                        snapshot.toObject(
                            PaymentConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: PaymentConfig()
                    }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(targetUid: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$targetUid"
        emitAll(
            db.collection("users").document(targetUid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyPurchases(targetUid: String): Flow<List<PurchaseRequest>> = flow {
        val uid = requireUserId()
        val path = "purchases"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", targetUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PurchaseRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPurchases(): Flow<List<PurchaseRequest>> = flow {
        val uid = requireUserId()
        val path = "purchases"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PurchaseRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Google Sign-In required")
            val uid = user.uid
            val email = user.email?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Google অ্যাকাউন্টের ইমেইল পাওয়া যায়নি।"))
            val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@"))
                .take(80)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to safeName,
                    "licenseActive" to false,
                    "licenseMethod" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (existing.getString("displayName") != safeName) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPurchase(
        method: PurchaseMethod,
        senderNumber: String,
        trxId: String,
        amountBdt: Int
    ): Result<Unit> {
        var docPath = "purchases"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Google Sign-In required")
            val uid = user.uid
            val email = user.email?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalArgumentException("অ্যাকাউন্টের ইমেইল পাওয়া যায়নি।"))
            val cleanSender = senderNumber.trim()
            val cleanTrx = trxId.trim().uppercase()
            val userName = (user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")).take(80)

            if (!Regex("^[0-9+\\-\\s]{10,20}$").matches(cleanSender)) {
                return Result.failure(IllegalArgumentException("সঠিক বিকাশ/নগদ মোবাইল নাম্বার দিন (কমপক্ষে ১০ সংখ্যা)।"))
            }
            if (cleanTrx.length !in 4..40) {
                return Result.failure(IllegalArgumentException("সঠিক Transaction ID (TrxID) লিখুন (৪–৪০ অক্ষর)।"))
            }
            if (amountBdt !in 1..100000) {
                return Result.failure(IllegalArgumentException("টাকার পরিমাণ সঠিক নয়।"))
            }

            val docRef = db.collection("purchases").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to email,
                "userName" to userName,
                "method" to method.name,
                "senderNumber" to cleanSender,
                "trxId" to cleanTrx,
                "amountBdt" to amountBdt.toLong(),
                "status" to PurchaseStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePaymentConfig(
        priceBdt: Int,
        bkashNumber: String,
        nagadNumber: String,
        adminEmail: String,
        paymentNote: String
    ): Result<Unit> {
        val docPath = "config/payment"
        return try {
            requireUserId()
            val cleanBkash = bkashNumber.trim()
            val cleanNagad = nagadNumber.trim()
            val cleanEmail = adminEmail.trim().lowercase()
            val cleanNote = paymentNote.trim().take(300)

            if (priceBdt !in 1..100000) {
                return Result.failure(IllegalArgumentException("দাম ১ থেকে ১০০০০০ টাকার মধ্যে হতে হবে।"))
            }
            val phoneRegex = Regex("^[0-9+\\-\\s]{10,20}$")
            if (!phoneRegex.matches(cleanBkash)) {
                return Result.failure(IllegalArgumentException("সঠিক বিকাশ নাম্বার দিন।"))
            }
            if (!phoneRegex.matches(cleanNagad)) {
                return Result.failure(IllegalArgumentException("সঠিক নগদ নাম্বার দিন।"))
            }
            if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(cleanEmail) || cleanEmail.length > 120) {
                return Result.failure(IllegalArgumentException("সঠিক অ্যাডমিন ইমেইল দিন।"))
            }

            val payload = mapOf(
                "priceBdt" to priceBdt.toLong(),
                "bkashNumber" to cleanBkash,
                "nagadNumber" to cleanNagad,
                "adminEmail" to cleanEmail,
                "paymentNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("config").document("payment")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(payload).await()
            } else {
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

    suspend fun approvePurchase(request: PurchaseRequest, adminNote: String): Result<Unit> {
        val docPath = "purchases/${request.id}"
        return try {
            requireUserId()
            require(request.id.isNotBlank() && request.userId.isNotBlank()) { "Invalid purchase request" }
            val cleanNote = adminNote.trim().take(250)

            val batch = db.batch()
            val purchaseRef = db.collection("purchases").document(request.id)
            val userRef = db.collection("users").document(request.userId)

            val purchaseUpdate = mapOf(
                "status" to PurchaseStatus.APPROVED.name,
                "adminNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val userUpdate = mapOf(
                "licenseActive" to true,
                "licenseMethod" to request.methodEnum.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(purchaseRef, purchaseUpdate)
            batch.update(userRef, userUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectPurchase(purchaseId: String, adminNote: String): Result<Unit> {
        val docPath = "purchases/$purchaseId"
        return try {
            requireUserId()
            require(purchaseId.isNotBlank()) { "Invalid purchase ID" }
            val cleanNote = adminNote.trim().take(250)
            db.collection("purchases").document(purchaseId).update(
                mapOf(
                    "status" to PurchaseStatus.REJECTED.name,
                    "adminNote" to cleanNote,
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

    suspend fun setUserLicense(targetUserId: String, active: Boolean): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Invalid user ID" }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "licenseActive" to active,
                    "licenseMethod" to if (active) "ADMIN" else "",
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
}
