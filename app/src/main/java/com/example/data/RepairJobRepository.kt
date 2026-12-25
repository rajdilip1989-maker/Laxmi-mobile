package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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

class RepairJobRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun jobsCollection(uid: String) =
        db.collection("users").document(uid).collection("repair_jobs")

    fun observeJobs(userId: String): Flow<List<RepairJob>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/repair_jobs"
        emitAll(
            jobsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RepairJob::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createJob(job: RepairJob): Result<Unit> {
        val safeJobNo = sanitizeJobId(job.effectiveJobNo.ifBlank { JobFormatters.generateJobNo() })
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/repair_jobs/$safeJobNo"
        return try {
            val uid = requireUserId()
            val normalized = validateAndNormalize(job, safeJobNo)
            val docRef = jobsCollection(uid).document(safeJobNo)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "jobNo" to safeJobNo,
                "customerName" to normalized.customerName,
                "phone" to normalized.phone,
                "alternatePhone" to normalized.alternatePhone,
                "company" to normalized.company,
                "model" to normalized.model,
                "imei1" to normalized.imei1,
                "imei2" to normalized.imei2,
                "problem" to normalized.problem,
                "condition" to normalized.condition,
                "workRequired" to normalized.workRequired,
                "repairCharge" to normalized.repairCharge,
                "partsCharge" to normalized.partsCharge,
                "advance" to normalized.advance,
                "total" to normalized.total,
                "balance" to normalized.balance,
                "status" to normalized.status,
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

    suspend fun updateJob(job: RepairJob): Result<Unit> {
        val jobId = sanitizeJobId(job.effectiveJobNo)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/repair_jobs/$jobId"
        return try {
            val uid = requireUserId()
            require(jobId.isNotBlank()) { "Job number is required for update." }
            val normalized = validateAndNormalize(job, jobId)
            val docRef = jobsCollection(uid).document(jobId)
            docPath = docRef.path
            val updates = mapOf(
                "customerName" to normalized.customerName,
                "phone" to normalized.phone,
                "alternatePhone" to normalized.alternatePhone,
                "company" to normalized.company,
                "model" to normalized.model,
                "imei1" to normalized.imei1,
                "imei2" to normalized.imei2,
                "problem" to normalized.problem,
                "condition" to normalized.condition,
                "workRequired" to normalized.workRequired,
                "repairCharge" to normalized.repairCharge,
                "partsCharge" to normalized.partsCharge,
                "advance" to normalized.advance,
                "total" to normalized.total,
                "balance" to normalized.balance,
                "status" to normalized.status,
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

    suspend fun updateStatus(jobId: String, newStatus: JobStatus): Result<Unit> {
        val cleanId = sanitizeJobId(jobId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/repair_jobs/$cleanId"
        return try {
            val uid = requireUserId()
            require(cleanId.isNotBlank()) { "Job number is required." }
            val docRef = jobsCollection(uid).document(cleanId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.label,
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

    suspend fun deleteJob(jobId: String): Result<Unit> {
        val cleanId = sanitizeJobId(jobId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/repair_jobs/$cleanId"
        return try {
            val uid = requireUserId()
            require(cleanId.isNotBlank()) { "Job number is required." }
            val docRef = jobsCollection(uid).document(cleanId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeJobId(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "-").take(40)

    private fun validateAndNormalize(job: RepairJob, jobNo: String): RepairJob {
        val customerName = job.customerName.trim().take(120)
        val phone = job.phone.trim().take(20)
        require(customerName.isNotEmpty()) { "Customer name is required." }
        require(phone.length in 7..20) { "Enter a valid 7–20 digit mobile number." }

        val repair = job.repairCharge.coerceIn(0L, 10_000_000L)
        val parts = job.partsCharge.coerceIn(0L, 10_000_000L)
        val advance = job.advance.coerceIn(0L, 10_000_000L)
        val total = (repair + parts).coerceIn(0L, 20_000_000L)
        val balance = (total - advance).coerceIn(-10_000_000L, 20_000_000L)
        val safeStatus = JobStatus.fromLabel(job.status).label

        return job.copy(
            jobNo = jobNo,
            customerName = customerName,
            phone = phone,
            alternatePhone = job.alternatePhone.trim().take(20),
            company = job.company.trim().take(60),
            model = job.model.trim().take(80),
            imei1 = job.imei1.trim().take(20),
            imei2 = job.imei2.trim().take(20),
            problem = job.problem.trim().take(1000),
            condition = job.condition.trim().take(500),
            workRequired = job.workRequired.trim().take(1000),
            repairCharge = repair,
            partsCharge = parts,
            advance = advance,
            total = total,
            balance = balance,
            status = safeStatus
        )
    }
}
