package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "kofiloddin10@gmail.com"
const val DEFAULT_PRICE_BDT = 299
const val DEFAULT_PAYMENT_NOTE = "বিকাশ বা নগদ থেকে Send Money করে আপনার নাম্বার এবং TrxID নিচে জমা দিন।"

enum class PurchaseMethod(val labelBn: String) {
    BKASH("বিকাশ"),
    NAGAD("নগদ");

    companion object {
        fun fromRaw(raw: String): PurchaseMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BKASH
    }
}

enum class PurchaseStatus(val labelBn: String) {
    PENDING("অপেক্ষমান"),
    APPROVED("অনুমোদিত"),
    REJECTED("বাতিল");

    companion object {
        fun fromRaw(raw: String): PurchaseStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    val priceBdt: Long = DEFAULT_PRICE_BDT.toLong(),
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val adminEmail: String = BOOTSTRAP_ADMIN_EMAIL,
    val paymentNote: String = DEFAULT_PAYMENT_NOTE,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safePriceInt: Int get() = priceBdt.toInt().coerceAtLeast(1)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val licenseActive: Boolean = false,
    val licenseMethod: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val method: String = PurchaseMethod.BKASH.name,
    val senderNumber: String = "",
    val trxId: String = "",
    val amountBdt: Long = 0L,
    val status: String = PurchaseStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val methodEnum: PurchaseMethod get() = PurchaseMethod.fromRaw(method)
    val statusEnum: PurchaseStatus get() = PurchaseStatus.fromRaw(status)
    val safeAmountInt: Int get() = amountBdt.toInt().coerceAtLeast(0)
}
