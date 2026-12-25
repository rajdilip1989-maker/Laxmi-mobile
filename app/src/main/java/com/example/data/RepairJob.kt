package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class JobStatus(val label: String) {
    PENDING("Pending"),
    WORKING("Working"),
    COMPLETED("Completed"),
    DELIVERED("Delivered");

    companion object {
        fun fromLabel(raw: String?): JobStatus =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class RepairJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobNo: String = "",
    val customerName: String = "",
    val phone: String = "",
    val alternatePhone: String = "",
    val company: String = "",
    val model: String = "",
    val imei1: String = "",
    val imei2: String = "",
    val problem: String = "",
    val condition: String = "",
    val workRequired: String = "",
    val repairCharge: Long = 0L,
    val partsCharge: Long = 0L,
    val advance: Long = 0L,
    val total: Long = 0L,
    val balance: Long = 0L,
    val status: String = JobStatus.PENDING.label,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: JobStatus
        get() = JobStatus.fromLabel(status)

    val effectiveJobNo: String
        get() = jobNo.ifBlank { id }

    val displayTimestamp: Timestamp
        get() = createdAt ?: updatedAt ?: Timestamp.now()

    val formattedDate: String
        get() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            .format(displayTimestamp.toDate())

    val formattedShortDate: String
        get() = SimpleDateFormat("dd MMM", Locale.getDefault())
            .format(displayTimestamp.toDate())
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object JobFormatters {
    fun generateJobNo(): String =
        "LM-" + SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())

    fun formatInr(amount: Long): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = formatIndianGrouping(absVal)
        return if (amount < 0) "-₹$formatted" else "₹$formatted"
    }

    fun formatRs(amount: Long): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = formatIndianGrouping(absVal)
        return if (amount < 0) "-Rs. $formatted" else "Rs. $formatted"
    }

    private fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    val popularBrands = listOf(
        "Vivo", "Samsung", "Xiaomi", "Realme", "Oppo", "Apple", "OnePlus", "Motorola"
    )
}
