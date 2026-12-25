package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JobStatus
import com.example.data.RepairJob
import com.example.data.RepairJobRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalJobs: Int = 0,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val totalDue: Long = 0L
)

class JobsViewModel(
    private val repository: RepairJobRepository,
    private val currentUserId: String
) : ViewModel() {

    val jobsState: StateFlow<UiState<List<RepairJob>>> = repository.observeJobs(currentUserId)
        .map<List<RepairJob>, UiState<List<RepairJob>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing repair jobs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load repair jobs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun consumeFeedbackMessage() {
        _feedbackMessage.value = null
    }

    fun computeMetrics(jobs: List<RepairJob>): DashboardMetrics = DashboardMetrics(
        totalJobs = jobs.size,
        activeCount = jobs.count { it.parsedStatus == JobStatus.PENDING || it.parsedStatus == JobStatus.WORKING },
        completedCount = jobs.count { it.parsedStatus == JobStatus.COMPLETED || it.parsedStatus == JobStatus.DELIVERED },
        totalDue = jobs.filter { it.balance > 0 }.sumOf { it.balance }
    )

    fun saveJob(job: RepairJob, isEditing: Boolean, onSuccess: () -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEditing) repository.updateJob(job) else repository.createJob(job)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Job sheet saved successfully"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not save job sheet."
            }
        }
    }

    fun updateStatus(jobId: String, newStatus: JobStatus) {
        viewModelScope.launch {
            val result = repository.updateStatus(jobId, newStatus)
            result.onSuccess {
                _feedbackMessage.value = "Status updated to ${newStatus.label}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not update status."
            }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            val result = repository.deleteJob(jobId)
            result.onSuccess {
                _feedbackMessage.value = "Job sheet deleted"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not delete job sheet."
            }
        }
    }

    private companion object {
        const val TAG = "JobsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
