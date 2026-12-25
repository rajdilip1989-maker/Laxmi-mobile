package in.laxmimobile.repair

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RepairJob(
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
    val repairCharge: Long = 0,
    val partsCharge: Long = 0,
    val advance: Long = 0,
    val total: Long = 0,
    val balance: Long = 0,
    val status: String = "Pending",
    val createdAt: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent { MaterialTheme { MainRouter() } }
    }
}

@Composable
fun MainRouter() {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (user == null) AuthScreen(auth) else JobsScreen(auth, user!!.uid, user!!.email ?: "")
}

@Composable
fun AuthScreen(auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Text("LAXMI MOBILE", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Mobile Repairing Management", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Text(if (isRegister) "Create Admin Account / नया अकाउंट" else "Admin Login / लॉगिन", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(password, { password = it }, label = { Text("Password (कम से कम 6 अक्षर)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
        Button(modifier = Modifier.fillMaxWidth(), enabled = email.isNotBlank() && password.length >= 6 && !busy, onClick = {
            busy = true; error = ""
            val task = if (isRegister) auth.createUserWithEmailAndPassword(email.trim(), password) else auth.signInWithEmailAndPassword(email.trim(), password)
            task.addOnCompleteListener { busy = false; if (!it.isSuccessful) error = it.exception?.localizedMessage ?: "Login failed" }
        }) { Text(if (busy) "Please wait..." else if (isRegister) "REGISTER" else "LOGIN") }
        TextButton(onClick = { isRegister = !isRegister; error = "" }) { Text(if (isRegister) "Already have account? Login" else "Create new admin account") }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Text("पहली बार Firebase में Email/Password sign-in enable करें। अपने अकाउंट का पासवर्ड किसी से साझा न करें।", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun JobsScreen(auth: FirebaseAuth, uid: String, email: String) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    var jobs by remember { mutableStateOf(listOf<RepairJob>()) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<RepairJob?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    DisposableEffect(uid) {
        val reg: ListenerRegistration = db.collection("repair_jobs").whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) message = err.localizedMessage ?: "Load error"
                else jobs = snap?.documents?.mapNotNull { d -> d.toObject(RepairJob::class.java) }?.sortedByDescending { it.createdAt } ?: emptyList()
            }
        onDispose { reg.remove() }
    }
    if (showForm) {
        JobForm(initial = selected, onCancel = { showForm = false; selected = null }, onSave = { job ->
            val data = hashMapOf<String, Any>(
                "jobNo" to job.jobNo, "customerName" to job.customerName, "phone" to job.phone,
                "alternatePhone" to job.alternatePhone, "company" to job.company, "model" to job.model,
                "imei1" to job.imei1, "imei2" to job.imei2, "problem" to job.problem,
                "condition" to job.condition, "workRequired" to job.workRequired,
                "repairCharge" to job.repairCharge, "partsCharge" to job.partsCharge,
                "advance" to job.advance, "total" to job.total, "balance" to job.balance,
                "status" to job.status, "createdAt" to job.createdAt, "ownerUid" to uid
            )
            db.collection("repair_jobs").document(job.jobNo).set(data)
                .addOnSuccessListener { message = "Job saved successfully"; showForm = false; selected = null }
                .addOnFailureListener { message = it.localizedMessage ?: "Save failed" }
        })
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("LAXMI MOBILE", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Admin: $email", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { auth.signOut() }) { Text("Logout") }
            }
            Button(modifier = Modifier.fillMaxWidth(), onClick = { selected = null; showForm = true }) { Text("+ NEW REPAIR JOB") }
            OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search name / mobile / job no.") }, singleLine = true)
            Text("Total Jobs: ${jobs.size}   •   Pending: ${jobs.count { it.status == "Pending" || it.status == "Working" }}", fontWeight = FontWeight.SemiBold)
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val filtered = jobs.filter { listOf(it.customerName, it.phone, it.jobNo, it.model).any { s -> s.contains(search, true) } }
                items(filtered, key = { it.jobNo }) { job ->
                    Card(Modifier.fillMaxWidth().clickable { selected = job; showForm = true }) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.customerName, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = { selected = job; showForm = true }, label = { Text(job.status) })
                            }
                            Text("${job.jobNo}  •  ${job.phone}")
                            Text("${job.company} ${job.model}  •  Total ₹${job.total}  •  Due ₹${job.balance}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { shareJob(context, job) }) { Text("Share") }
                                TextButton(onClick = { sharePdf(context, job) }) { Text("PDF") }
                                TextButton(onClick = {
                                    db.collection("repair_jobs").document(job.jobNo).delete()
                                        .addOnSuccessListener { message = "Job deleted" }
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JobForm(initial: RepairJob?, onCancel: () -> Unit, onSave: (RepairJob) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(initial?.customerName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var alt by remember { mutableStateOf(initial?.alternatePhone ?: "") }
    var company by remember { mutableStateOf(initial?.company ?: "Vivo") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var imei1 by remember { mutableStateOf(initial?.imei1 ?: "") }
    var imei2 by remember { mutableStateOf(initial?.imei2 ?: "") }
    var problem by remember { mutableStateOf(initial?.problem ?: "") }
    var condition by remember { mutableStateOf(initial?.condition ?: "") }
    var work by remember { mutableStateOf(initial?.workRequired ?: "") }
    var repair by remember { mutableStateOf((initial?.repairCharge ?: 0).toString()) }
    var parts by remember { mutableStateOf((initial?.partsCharge ?: 0).toString()) }
    var advance by remember { mutableStateOf((initial?.advance ?: 0).toString()) }
    var status by remember { mutableStateOf(initial?.status ?: "Pending") }
    var expanded by remember { mutableStateOf(false) }
    val total = (repair.toLongOrNull() ?: 0) + (parts.toLongOrNull() ?: 0)
    val balance = total - (advance.toLongOrNull() ?: 0)
    val jobNo = initial?.jobNo ?: ("LM-" + SimpleDateFormat("yyMMdd-HHmmss", Locale.getDefault()).format(Date()))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(if (initial == null) "NEW JOB SHEET" else "EDIT JOB SHEET", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Job No: $jobNo")
        Field("Customer Name / ग्राहक नाम", name) { name = it }
        Field("Mobile Number / मोबाइल नंबर", phone, number = true) { phone = it }
        Field("Alternate Number", alt, number = true) { alt = it }
        Field("Company", company) { company = it }
        Field("Mobile Model", model) { model = it }
        Field("IMEI 1", imei1, number = true) { imei1 = it }
        Field("IMEI 2", imei2, number = true) { imei2 = it }
        Field("Customer Problem", problem, true) { problem = it }
        Field("Mobile Condition", condition, true) { condition = it }
        Field("Work / Parts Required", work, true) { work = it }
        Field("Repairing Charge ₹", repair, number = true) { repair = it }
        Field("Parts Charge ₹", parts, number = true) { parts = it }
        Field("Advance ₹", advance, number = true) { advance = it }
        Card { Column(Modifier.padding(12.dp)) { Text("Total: ₹$total", fontWeight = FontWeight.Bold); Text("Balance: ₹$balance") } }
        Box {
            OutlinedButton(onClick = { expanded = true }) { Text("Status: $status  ▾") }
            DropdownMenu(expanded, { expanded = false }) {
                listOf("Pending", "Working", "Completed", "Delivered").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { status = it; expanded = false }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.weight(1f), enabled = name.isNotBlank() && phone.length >= 10, onClick = {
                onSave(RepairJob(jobNo, name, phone, alt, company, model, imei1, imei2, problem, condition, work,
                    repair.toLongOrNull() ?: 0, parts.toLongOrNull() ?: 0, advance.toLongOrNull() ?: 0, total, balance, status,
                    initial?.createdAt ?: System.currentTimeMillis()))
            }) { Text("SAVE / सेव करें") }
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
        }
        Text("IMEI ग्राहक की सहमति से ही दर्ज करें। फोन का PIN/Password न लिखें।", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun Field(label: String, value: String, multiline: Boolean = false, number: Boolean = false, onValue: (String) -> Unit) {
    OutlinedTextField(value, onValue, label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
        singleLine = !multiline, minLines = if (multiline) 2 else 1,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))
}

fun shareJob(context: android.content.Context, job: RepairJob) {
    val body = jobText(job)
    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, body) }
    context.startActivity(Intent.createChooser(intent, "Share LAXMI MOBILE Job Sheet"))
}

fun jobText(j: RepairJob) = """
LAXMI MOBILE
MOBILE REPAIRING JOB SHEET
Job No: ${j.jobNo}
Date: ${SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date(j.createdAt))}
Customer: ${j.customerName}
Mobile: ${j.phone}
Alternate: ${j.alternatePhone}
Company: ${j.company}
Model: ${j.model}
IMEI 1: ${j.imei1}
IMEI 2: ${j.imei2}
Problem: ${j.problem}
Condition: ${j.condition}
Work Required: ${j.workRequired}
Repairing Charge: Rs. ${j.repairCharge}
Parts Charge: Rs. ${j.partsCharge}
Total: Rs. ${j.total}
Advance: Rs. ${j.advance}
Balance: Rs. ${j.balance}
Status: ${j.status}
Thank you - LAXMI MOBILE
""".trimIndent()

fun sharePdf(context: android.content.Context, job: RepairJob) {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val paint = Paint().apply { textSize = 14f; isAntiAlias = true }
    var y = 55f
    jobText(job).lines().forEachIndexed { index, line ->
        paint.textSize = if (index == 0) 22f else 12f
        paint.isFakeBoldText = index == 0
        page.canvas.drawText(line.take(90), 42f, y, paint)
        y += if (index == 0) 34f else 25f
    }
    doc.finishPage(page)
    val file = File(context.cacheDir, "${job.jobNo}.pdf")
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
    val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share / Print Job Sheet PDF"))
}
