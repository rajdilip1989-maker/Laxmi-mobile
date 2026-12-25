package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.RepairJob
import com.example.data.RepairJobRepository
import com.example.ui.JobsViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.JobFormScreen
import com.example.ui.screens.JobsDashboardScreen
import com.example.ui.theme.LaxmiMobileTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LaxmiMobileTheme {
                LaxmiMobileApp()
            }
        }
    }
}

@Composable
fun LaxmiMobileApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedJobsHost(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedJobsHost(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val jobsViewModel: JobsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JobsViewModel(
                    repository = RepairJobRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val jobsState by jobsViewModel.jobsState.collectAsStateWithLifecycle()
    val isSaving by jobsViewModel.isSaving.collectAsStateWithLifecycle()
    val feedbackMessage by jobsViewModel.feedbackMessage.collectAsStateWithLifecycle()

    var showForm by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<RepairJob?>(null) }

    Crossfade(targetState = showForm, label = "screen_transition") { formOpen ->
        if (formOpen) {
            JobFormScreen(
                initial = editingJob,
                isSaving = isSaving,
                onCancel = {
                    showForm = false
                    editingJob = null
                },
                onSave = { job ->
                    jobsViewModel.saveJob(
                        job = job,
                        isEditing = editingJob != null,
                        onSuccess = {
                            showForm = false
                            editingJob = null
                        }
                    )
                }
            )
        } else {
            JobsDashboardScreen(
                userEmail = userEmail,
                jobsState = jobsState,
                feedbackMessage = feedbackMessage,
                onFeedbackConsumed = jobsViewModel::consumeFeedbackMessage,
                metricsProvider = jobsViewModel::computeMetrics,
                onNewJob = {
                    editingJob = null
                    showForm = true
                },
                onEditJob = { job ->
                    editingJob = job
                    showForm = true
                },
                onStatusChange = jobsViewModel::updateStatus,
                onDeleteJob = jobsViewModel::deleteJob,
                onSignOut = {
                    val credentialManager = CredentialManager.create(context)
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}
