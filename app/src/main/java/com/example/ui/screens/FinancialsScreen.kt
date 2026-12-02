package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.util.JalaliCalendar
import com.example.util.toLatinDigits
import com.example.util.toPersianDigits
import com.example.util.toTomanString
import com.example.viewmodel.ClinicViewModel

@Composable
fun FinancialsScreen(
    viewModel: ClinicViewModel,
    onBack: (() -> Unit)? = null
) {
    val financials by viewModel.financials.collectAsState()
    val doctorShares by viewModel.doctorShares.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()
    val activeStaff by viewModel.activeStaff.collectAsState()

    val sections = listOf(
        "همه تراکنش‌ها",
        "چک صیادی",
        "چک ضمانت",
        "اقساط",
        "بدهکاران",
        "سهم پزشکان"
    )
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = AppModule.FINANCIALS.palette

    val totalReceived = remember(financials) { financials.sumOf { it.paidAmount } }
    val totalDebt = remember(financials) { financials.sumOf { it.remainingAmount } }

    val filtered = remember(financials, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        financials.filter { f ->
            val matchQ = q.isEmpty() ||
                f.patientName.lowercase().contains(q) ||
                f.treatmentSummary.lowercase().contains(q) ||
                f.chequeNumber.contains(q) ||
                f.sayadiId.contains(q)
            val matchS = when (selectedSection) {
                1 -> f.paymentType == "CHEQUE"
                2 -> f.paymentType == "GUARANTEE_CHEQUE"
                3 -> f.paymentType == "INSTALLMENT"
                4 -> f.remainingAmount > 0L
                else -> true
            }
            matchQ && matchS
        }
    }

    MinaModuleShell(
        title = AppModule.FINANCIALS.titleFa,
        subtitle = "اقساط، چک صیادی، ضمانت، بدهکاران و سهم‌بندی پزشکان",
        icon = iconForModule(AppModule.FINANCIALS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = "سند مالی"
    ) {
        if (!activeStaff.canViewFinancials && activeStaff.role != "MANAGER") {
            EmptyModuleState(
                icon = Icons.Rounded.Lock,
                title = "دسترسی مالی محدود شده است",
                subtitle = "پروفایل فعال فعلی (${activeStaff.fullName}) مجوز مشاهده گزارشات مالی را ندارد. از پروفایل مدیر (دکتر مهدی امیری) وارد شوید.",
                accentColor = palette.primary
            )
            return@MinaModuleShell
        }

        if (selectedSection == 5) {
            // Doctor Revenue-Share Tab (3 exact calculation formulas + special Manager breakdown)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    val managerClinicResidual = doctorShares.filter { it.role != "MANAGER" }.sumOf { it.clinicShare }
                    val managerDirect = doctorShares.filter { it.role == "MANAGER" }.sumOf { it.doctorShare }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("سهم ویژه مدیر مطب (دکتر مهدی امیری)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                            Text("خالص کارکرد شخصی: ${managerDirect.toTomanString()}", style = MaterialTheme.typography.bodyMedium)
                            Text("سهم کلینیک از پزشکان همکار: ${managerClinicResidual.toTomanString()}", style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "جمع کل درآمد خالص مدیر: ${(managerDirect + managerClinicResidual).toTomanString()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00897B)
                            )
                        }
                    }
                }

                items(doctorShares) { ds ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.22f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ds.doctorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(shape = RoundedCornerShape(10.dp), color = palette.softTint) {
                                    Text(
                                        text = DentalLabels.labelFor(DentalLabels.compensationModels, ds.compensationModel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text("تعداد درمان: ${ds.treatmentCount.toPersianDigits()} | کل کارکرد: ${ds.grossProduction.toTomanString()}", style = MaterialTheme.typography.bodySmall)
                            Text("کسر هزینه لابراتوار: ${ds.totalLabCost.toTomanString()}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                            val formulaDesc = when (ds.compensationModel) {
                                "HALF_AFTER_LAB" -> "فرمول: (کارکرد − لابراتوار) ÷ ۲"
                                "FIXED_PER_TREATMENT" -> "فرمول: دستمزد ثابت ${ds.fixedFeeAmount.toTomanString()} × تعداد"
                                else -> "فرمول: ${ds.commissionPercent.toPersianDigits()}٪ از خالص پس از لابراتوار"
                            }
                            Text(formulaDesc, style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("سهم پزشک: ${ds.doctorShare.toTomanString()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary)
                                Text("سهم مطب: ${ds.clinicShare.toTomanString()}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00897B))
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Summary bar
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("کل دریافتی", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                Text(totalReceived.toTomanString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF00A878))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("مانده / بدهی بیماران", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                Text(totalDebt.toTomanString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFD81B48))
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "سند مالی در این بخش ثبت نشده است",
                            subtitle = "پرداخت نقدی، کارتخوان، اقساط، چک صیادی و چک ضمانت را با یادآوری چندروز قبل ثبت کنید.",
                            accentColor = palette.primary,
                            actionLabel = "ثبت سند مالی",
                            onAction = { showAddDialog = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { fin ->
                        ExpandableClinicCard(
                            accentColor = palette.primary,
                            headerContent = {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(fin.patientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Surface(shape = RoundedCornerShape(8.dp), color = palette.softTint) {
                                            Text(
                                                DentalLabels.labelFor(DentalLabels.paymentTypes, fin.paymentType),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text("${fin.treatmentSummary} • ${fin.doctorName}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                }
                            },
                            summaryContent = {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("سررسید: ${fin.dueDateJalali.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                    Text(
                                        text = if (fin.remainingAmount > 0L) "مانده: ${fin.remainingAmount.toTomanString()}" else "تسویه کامل",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (fin.remainingAmount > 0L) Color(0xFFD81B48) else Color(0xFF00A878)
                                    )
                                }
                            },
                            expandedContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("مبلغ کل: ${fin.totalAmount.toTomanString()} | پرداختی: ${fin.paidAmount.toTomanString()}", style = MaterialTheme.typography.bodySmall)
                                    if (fin.palmerTooth.isNotBlank()) Text("شماره دندان پالمر: ${fin.palmerTooth}", style = MaterialTheme.typography.bodySmall)
                                    if (fin.chequeNumber.isNotBlank()) {
                                        Text("شماره چک: ${fin.chequeNumber.toPersianDigits()} | بانک: ${fin.chequeBank} | صیادی: ${fin.sayadiId.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = palette.primary)
                                    }
                                    if (fin.paymentType == "INSTALLMENT") {
                                        Text("قسط ${fin.installmentIndex.toPersianDigits()} از ${fin.installmentTotal.toPersianDigits()}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("یادآوری: ${fin.reminderDaysBefore.toPersianDigits()} روز قبل از سررسید", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (fin.status != "PAID") {
                                            Button(
                                                onClick = { viewModel.settleFinancial(fin) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A878)),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("ثبت تسویه کامل")
                                            }
                                        }
                                        if (activeStaff.canDeleteRecords || activeStaff.role == "MANAGER") {
                                            OutlinedButton(
                                                onClick = { viewModel.deleteItem("financials", fin.id) },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("حذف", color = Color(0xFFD81B48))
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        FinancialEditorDialog(
            patients = patients,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = { showAddDialog = false },
            onSave = { fin -> viewModel.saveFinancial(fin) { showAddDialog = false } }
        )
    }
}

@Composable
private fun FinancialEditorDialog(
    patients: List<Patient>,
    doctors: List<String>,
    onDismiss: () -> Unit,
    onSave: (FinancialRecord) -> Unit
) {
    val today = remember { JalaliCalendar.today().toIsoString() }
    var patientName by remember { mutableStateOf(patients.firstOrNull()?.fullName ?: "") }
    var patientId by remember { mutableStateOf(patients.firstOrNull()?.id ?: "direct") }
    var doctorName by remember { mutableStateOf(doctors.first()) }
    var summary by remember { mutableStateOf("") }
    var palmerTooth by remember { mutableStateOf("") }
    var paymentType by remember { mutableStateOf("CHEQUE") }
    var totalStr by remember { mutableStateOf("") }
    var paidStr by remember { mutableStateOf("0") }
    var dueDate by remember { mutableStateOf(today) }
    var chequeNo by remember { mutableStateOf("") }
    var chequeBank by remember { mutableStateOf("") }
    var sayadiId by remember { mutableStateOf("") }
    var instIdx by remember { mutableStateOf("1") }
    var instTotal by remember { mutableStateOf("3") }
    var reminderDays by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت سند مالی / چک / قسط", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("نام بیمار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("شرح درمان / بابت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = doctorName, onValueChange = { doctorName = it }, label = { Text("پزشک") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = palmerTooth, onValueChange = { palmerTooth = it }, label = { Text("دندان پالمر") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("روش پرداخت:", style = MaterialTheme.typography.labelMedium)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DentalLabels.paymentTypes.take(3).forEach { (code, lbl) ->
                            FilterChip(selected = paymentType == code, onClick = { paymentType = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DentalLabels.paymentTypes.drop(3).forEach { (code, lbl) ->
                            FilterChip(selected = paymentType == code, onClick = { paymentType = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = totalStr, onValueChange = { totalStr = it }, label = { Text("مبلغ کل (تومان)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("پرداخت فعلی") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("تاریخ سررسید شمسی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (paymentType == "CHEQUE" || paymentType == "GUARANTEE_CHEQUE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = chequeNo, onValueChange = { chequeNo = it }, label = { Text("شماره چک") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = chequeBank, onValueChange = { chequeBank = it }, label = { Text("نام بانک") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = sayadiId, onValueChange = { sayadiId = it }, label = { Text("شناسه ۱۶ رقمی صیادی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (paymentType == "INSTALLMENT") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = instIdx, onValueChange = { instIdx = it }, label = { Text("شماره قسط") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = instTotal, onValueChange = { instTotal = it }, label = { Text("تعداد کل اقساط") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = reminderDays, onValueChange = { reminderDays = it }, label = { Text("یادآوری (روز قبل)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalStr.toLatinDigits().toLongOrNull() ?: 0L
                    val paid = paidStr.toLatinDigits().toLongOrNull() ?: 0L
                    val status = when {
                        total > 0L && paid >= total -> "PAID"
                        paid > 0L -> "PARTIAL"
                        else -> "PENDING"
                    }
                    onSave(
                        FinancialRecord(
                            patientId = patientId,
                            patientName = patientName,
                            doctorName = doctorName,
                            treatmentSummary = summary,
                            palmerTooth = palmerTooth,
                            paymentType = paymentType,
                            totalAmount = total,
                            paidAmount = paid,
                            dueDateJalali = dueDate.toLatinDigits(),
                            chequeNumber = chequeNo.toLatinDigits(),
                            chequeBank = chequeBank,
                            sayadiId = sayadiId.toLatinDigits(),
                            installmentIndex = instIdx.toLatinDigits().toLongOrNull() ?: 1L,
                            installmentTotal = instTotal.toLatinDigits().toLongOrNull() ?: 1L,
                            status = status,
                            reminderDaysBefore = reminderDays.toLatinDigits().toLongOrNull() ?: 3L
                        )
                    )
                },
                enabled = patientName.isNotBlank() && summary.isNotBlank()
            ) { Text("ذخیره سند مالی") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
