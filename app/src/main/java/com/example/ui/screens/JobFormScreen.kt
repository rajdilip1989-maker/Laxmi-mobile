package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.JobFormatters
import com.example.data.JobStatus
import com.example.data.RepairJob
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronGold

@Composable
fun JobFormScreen(
    initial: RepairJob?,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onSave: (RepairJob) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !isSaving, onBack = onCancel)

    val isEditing = initial != null
    val jobNo = remember(initial) {
        initial?.effectiveJobNo?.ifBlank { JobFormatters.generateJobNo() }
            ?: JobFormatters.generateJobNo()
    }

    var customerName by remember(initial) { mutableStateOf(initial?.customerName ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var altPhone by remember(initial) { mutableStateOf(initial?.alternatePhone ?: "") }
    var company by remember(initial) { mutableStateOf(initial?.company ?: "Vivo") }
    var model by remember(initial) { mutableStateOf(initial?.model ?: "") }
    var imei1 by remember(initial) { mutableStateOf(initial?.imei1 ?: "") }
    var imei2 by remember(initial) { mutableStateOf(initial?.imei2 ?: "") }
    var problem by remember(initial) { mutableStateOf(initial?.problem ?: "") }
    var condition by remember(initial) { mutableStateOf(initial?.condition ?: "") }
    var workRequired by remember(initial) { mutableStateOf(initial?.workRequired ?: "") }
    var repairChargeText by remember(initial) { mutableStateOf((initial?.repairCharge ?: 0L).let { if (it == 0L && !isEditing) "" else it.toString() }) }
    var partsChargeText by remember(initial) { mutableStateOf((initial?.partsCharge ?: 0L).let { if (it == 0L && !isEditing) "" else it.toString() }) }
    var advanceText by remember(initial) { mutableStateOf((initial?.advance ?: 0L).let { if (it == 0L && !isEditing) "" else it.toString() }) }
    var status by remember(initial) { mutableStateOf(initial?.parsedStatus ?: JobStatus.PENDING) }
    var showValidationError by remember { mutableStateOf(false) }

    val repairCharge = (repairChargeText.toLongOrNull() ?: 0L).coerceAtLeast(0L)
    val partsCharge = (partsChargeText.toLongOrNull() ?: 0L).coerceAtLeast(0L)
    val advance = (advanceText.toLongOrNull() ?: 0L).coerceAtLeast(0L)
    val total = repairCharge + partsCharge
    val balance = total - advance

    val nameValid = customerName.trim().isNotEmpty()
    val phoneValid = phone.trim().length in 7..20

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = NavyPrimary,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = onCancel,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back),
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) stringResource(R.string.edit_job_sheet) else stringResource(R.string.new_job_sheet),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Job No: $jobNo",
                            style = MaterialTheme.typography.bodySmall,
                            color = SaffronGold
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("cancel_job_button")
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            if (!nameValid || !phoneValid) {
                                showValidationError = true
                                return@Button
                            }
                            onSave(
                                RepairJob(
                                    id = initial?.id ?: jobNo,
                                    userId = initial?.userId ?: "",
                                    jobNo = jobNo,
                                    customerName = customerName.trim(),
                                    phone = phone.trim(),
                                    alternatePhone = altPhone.trim(),
                                    company = company.trim(),
                                    model = model.trim(),
                                    imei1 = imei1.trim(),
                                    imei2 = imei2.trim(),
                                    problem = problem.trim(),
                                    condition = condition.trim(),
                                    workRequired = workRequired.trim(),
                                    repairCharge = repairCharge,
                                    partsCharge = partsCharge,
                                    advance = advance,
                                    total = total,
                                    balance = balance,
                                    status = status.label,
                                    createdAt = initial?.createdAt,
                                    updatedAt = initial?.updatedAt
                                )
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_job_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = SaffronGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                tint = SaffronGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.save_job),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentWidth = if (maxWidth > 720.dp) 660.dp else maxWidth

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = contentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Status selector
                FormSectionCard(
                    title = "Workflow Status",
                    icon = Icons.Rounded.Info
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        JobStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Customer details
                FormSectionCard(
                    title = "Customer Details / ग्राहक जानकारी",
                    icon = Icons.Rounded.Person
                ) {
                    FormField(
                        label = "Customer Name / ग्राहक नाम *",
                        value = customerName,
                        onValueChange = { customerName = it },
                        isError = showValidationError && !nameValid,
                        supportingText = if (showValidationError && !nameValid) stringResource(R.string.error_invalid_name) else null,
                        capitalization = KeyboardCapitalization.Words,
                        testTag = "customer_name_input"
                    )
                    FormField(
                        label = "Mobile Number / मोबाइल नंबर *",
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(20) },
                        keyboardType = KeyboardType.Phone,
                        isError = showValidationError && !phoneValid,
                        supportingText = if (showValidationError && !phoneValid) stringResource(R.string.error_invalid_phone) else null,
                        testTag = "customer_phone_input"
                    )
                    FormField(
                        label = "Alternate Number (Optional)",
                        value = altPhone,
                        onValueChange = { altPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(20) },
                        keyboardType = KeyboardType.Phone
                    )
                }

                // Device details
                FormSectionCard(
                    title = "Device Details",
                    icon = Icons.Rounded.Smartphone
                ) {
                    Text(
                        text = "Quick brand select",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        JobFormatters.popularBrands.forEach { brand ->
                            FilterChip(
                                selected = company.equals(brand, ignoreCase = true),
                                onClick = { company = brand },
                                label = { Text(brand) }
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FormField(
                            label = "Company",
                            value = company,
                            onValueChange = { company = it.take(60) },
                            capitalization = KeyboardCapitalization.Words,
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            label = "Mobile Model",
                            value = model,
                            onValueChange = { model = it.take(80) },
                            capitalization = KeyboardCapitalization.Words,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FormField(
                        label = "IMEI 1",
                        value = imei1,
                        onValueChange = { imei1 = it.filter(Char::isDigit).take(20) },
                        keyboardType = KeyboardType.Number
                    )
                    FormField(
                        label = "IMEI 2 (Optional)",
                        value = imei2,
                        onValueChange = { imei2 = it.filter(Char::isDigit).take(20) },
                        keyboardType = KeyboardType.Number
                    )
                    Text(
                        text = stringResource(R.string.imei_consent_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Inspection & Work
                FormSectionCard(
                    title = "Inspection & Work",
                    icon = Icons.Rounded.Build
                ) {
                    FormField(
                        label = "Customer Problem / खराबी",
                        value = problem,
                        onValueChange = { problem = it.take(1000) },
                        multiline = true
                    )
                    FormField(
                        label = "Mobile Condition",
                        value = condition,
                        onValueChange = { condition = it.take(500) },
                        multiline = true
                    )
                    FormField(
                        label = "Work / Parts Required",
                        value = workRequired,
                        onValueChange = { workRequired = it.take(1000) },
                        multiline = true
                    )
                }

                // Billing summary
                FormSectionCard(
                    title = "Billing / बिल हिसाब",
                    icon = Icons.Rounded.CurrencyRupee
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FormField(
                            label = "Repair ₹",
                            value = repairChargeText,
                            onValueChange = { repairChargeText = it.filter(Char::isDigit).take(8) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            label = "Parts ₹",
                            value = partsChargeText,
                            onValueChange = { partsChargeText = it.filter(Char::isDigit).take(8) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FormField(
                        label = "Advance Received ₹",
                        value = advanceText,
                        onValueChange = { advanceText = it.filter(Char::isDigit).take(8) },
                        keyboardType = KeyboardType.Number
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total Bill",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = JobFormatters.formatInr(total),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (balance > 0) "Balance Due" else "Fully Paid",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (balance > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = JobFormatters.formatInr(balance),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (balance > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    multiline: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    isError: Boolean = false,
    supportingText: String? = null,
    testTag: String? = null
) {
    val fieldModifier = modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = !multiline,
        minLines = if (multiline) 2 else 1,
        maxLines = if (multiline) 4 else 1,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization
        ),
        modifier = fieldModifier
    )
}
