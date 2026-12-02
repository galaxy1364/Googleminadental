package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
fun PatientsScreen(
    viewModel: ClinicViewModel,
    onBack: (() -> Unit)? = null,
    onJumpToModule: (AppModule) -> Unit
) {
    val patients by viewModel.patients.collectAsState()
    val treatments by viewModel.treatments.collectAsState()
    val labOrders by viewModel.labOrders.collectAsState()
    val implants by viewModel.implants.collectAsState()
    val financials by viewModel.financials.collectAsState()
    val staff by viewModel.staff.collectAsState()

    val sections = listOf(
        "همه پرونده‌ها",
        "در حال درمان",
        "چارت پالمر",
        "لابراتوار بیماران",
        "ایمپلنت بیماران",
        "مالی و بدهکاران"
    )
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var editingPatient by remember { mutableStateOf<Patient?>(null) }
    var showPatientDialog by remember { mutableStateOf(false) }
    var selectedPalmerPatientId by remember { mutableStateOf<String?>(null) }

    val palette = AppModule.PATIENTS.palette

    val filteredPatients = remember(patients, selectedSection, searchQuery, labOrders, implants, financials) {
        val q = searchQuery.trim().lowercase()
        patients.filter { p ->
            val matchesQuery = q.isEmpty() ||
                p.fullName.lowercase().contains(q) ||
                p.fileNumber.lowercase().contains(q) ||
                p.phone.contains(q)
            val matchesSection = when (selectedSection) {
                1 -> p.activeStage != "COMPLETED"
                3 -> labOrders.any { it.patientId == p.id || it.patientName == p.fullName }
                4 -> implants.any { it.patientId == p.id || it.patientName == p.fullName }
                5 -> p.remainingBalance > 0L || financials.any { (it.patientId == p.id || it.patientName == p.fullName) && it.remainingAmount > 0L }
                else -> true
            }
            matchesQuery && matchesSection
        }
    }

    MinaModuleShell(
        title = AppModule.PATIENTS.titleFa,
        subtitle = "${patients.size.toPersianDigits()} پرونده فعال در کلینیک",
        icon = iconForModule(AppModule.PATIENTS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = {
            editingPatient = null
            showPatientDialog = true
        },
        addLabel = "پرونده جدید"
    ) {
        if (selectedSection == 2) {
            // Interactive Palmer Chart View for chosen patient
            val activePatient = patients.firstOrNull { it.id == selectedPalmerPatientId } ?: patients.firstOrNull()
            if (activePatient == null) {
                EmptyModuleState(
                    icon = Icons.Rounded.MedicalInformation,
                    title = "هنوز پرونده بیماری ثبت نشده است",
                    subtitle = "ابتدا یک پرونده بیمار ایجاد کنید تا چارت دندانی پالمر برای او فعال شود.",
                    accentColor = palette.primary,
                    actionLabel = "ثبت اولین بیمار",
                    onAction = { showPatientDialog = true }
                )
            } else {
                PatientPalmerTab(
                    patients = patients,
                    activePatient = activePatient,
                    accentColor = palette.primary,
                    onSelectPatient = { selectedPalmerPatientId = it.id },
                    onUpdatePalmer = { chart -> viewModel.updatePatientPalmer(activePatient.id, chart) }
                )
            }
        } else if (filteredPatients.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.PeopleAlt,
                title = "پرونده‌ای یافت نشد",
                subtitle = "برای ثبت پرونده بیمار جدید با شماره پرونده قابل ویرایش، دکمه بالا را لمس کنید.",
                accentColor = palette.primary,
                actionLabel = "ثبت پرونده بیمار",
                onAction = {
                    editingPatient = null
                    showPatientDialog = true
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredPatients, key = { it.id }) { patient ->
                    val pTreatments = treatments.filter { it.patientId == patient.id || it.patientName == patient.fullName }
                    val pLabs = labOrders.filter { it.patientId == patient.id || it.patientName == patient.fullName }
                    val pImplants = implants.filter { it.patientId == patient.id || it.patientName == patient.fullName }
                    val pFins = financials.filter { it.patientId == patient.id || it.patientName == patient.fullName }
                    val billed = (patient.totalBilled + pTreatments.sumOf { it.finalPrice }).coerceAtLeast(pFins.sumOf { it.totalAmount })
                    val paid = (patient.totalPaid + pFins.sumOf { it.paidAmount })
                    val balance = (billed - paid).coerceAtLeast(0L)

                    ExpandableClinicCard(
                        accentColor = palette.primary,
                        headerContent = {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = patient.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MinaInk
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.softTint
                                    ) {
                                        Text(
                                            text = "پرونده ${patient.fileNumber.toPersianDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${patient.phone.toPersianDigits()} • ${patient.assignedDoctorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInkSecondary
                                )
                            }
                        },
                        summaryContent = {
                            StagePipelineTrack(
                                stages = DentalLabels.patientStages,
                                currentStageCode = patient.activeStage,
                                accentColor = palette.primary,
                                onStageClick = { nextStage ->
                                    viewModel.updatePatientStage(patient.id, nextStage)
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "کل درمان: ${billed.toTomanString()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MinaInk
                                )
                                Text(
                                    text = "مانده: ${balance.toTomanString()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (balance > 0L) Color(0xFFD81B48) else Color(0xFF00A878)
                                )
                            }
                        },
                        expandedContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (patient.allergies.isNotBlank() || patient.medicalNotes.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFFF4E5)
                                    ) {
                                        Text(
                                            text = "هشدار پزشکی: ${patient.allergies} ${patient.medicalNotes}".trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF8C4A00),
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                // Treatments breakdown on patient card
                                Text(
                                    text = "درمان‌های ثبت‌شده (${pTreatments.size.toPersianDigits()})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primary
                                )
                                if (pTreatments.isEmpty()) {
                                    Text("هنوز درمانی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                } else {
                                    pTreatments.take(4).forEach { tr ->
                                        Text(
                                            text = "• ${tr.serviceName} | ${DentalLabels.palmerDisplay(tr.palmerQuadrant, tr.toothNumber)} | ${tr.doctorName} | ${tr.jalaliDate.toPersianDigits()} | ${tr.finalPrice.toTomanString()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MinaInk
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AssistChip(
                                        onClick = {
                                            selectedPalmerPatientId = patient.id
                                            selectedSection = 2
                                        },
                                        label = { Text("پالمر (${patient.palmerChart.size.toPersianDigits()})") }
                                    )
                                    AssistChip(
                                        onClick = { onJumpToModule(AppModule.LAB) },
                                        label = { Text("لابراتوار (${pLabs.size.toPersianDigits()})") }
                                    )
                                    AssistChip(
                                        onClick = { onJumpToModule(AppModule.IMPLANTS) },
                                        label = { Text("ایمپلنت (${pImplants.size.toPersianDigits()})") }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editingPatient = patient
                                            showPatientDialog = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ویرایش پرونده")
                                    }
                                    FilledTonalButton(
                                        onClick = { onJumpToModule(AppModule.TREATMENTS) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ثبت درمان")
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showPatientDialog) {
        PatientEditorDialog(
            existing = editingPatient,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            nextSuggestedFileNumber = "MD-${JalaliCalendar.today().year}-${(patients.size + 101)}",
            onDismiss = { showPatientDialog = false },
            onSave = { p ->
                viewModel.savePatient(p) { showPatientDialog = false }
            }
        )
    }
}

@Composable
private fun PatientPalmerTab(
    patients: List<Patient>,
    activePatient: Patient,
    accentColor: Color,
    onSelectPatient: (Patient) -> Unit,
    onUpdatePalmer: (Map<String, String>) -> Unit
) {
    var selectedToothKey by remember { mutableStateOf<String?>(null) }
    var toothNote by remember { mutableStateOf("") }
    val presetStatuses = listOf("درمان ریشه", "ترمیم کامپوزیت", "روکش زیرکونیا", "ایمپلنت", "کشیدن دندان", "پاک کردن وضعیت")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Patient switcher row
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.92f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("انتخاب بیمار برای چارت پالمر:", style = MaterialTheme.typography.labelLarge, color = accentColor)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    patients.take(4).forEach { p ->
                        FilterChip(
                            selected = p.id == activePatient.id,
                            onClick = { onSelectPatient(p) },
                            label = { Text(p.fullName) }
                        )
                    }
                }
            }
        }

        PalmerDentalChart(
            toothStates = activePatient.palmerChart,
            selectedKey = selectedToothKey,
            accentColor = accentColor,
            onToothSelected = { quad, num ->
                val key = "${quad}_$num"
                selectedToothKey = key
                toothNote = activePatient.palmerChart[key].orEmpty()
            }
        )

        if (selectedToothKey != null) {
            val parts = selectedToothKey!!.split("_")
            val quad = parts.getOrNull(0) ?: "UR"
            val toothNum = parts.getOrNull(1)?.toLongOrNull() ?: 1L
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "وضعیت دندان ${DentalLabels.palmerDisplay(quad, toothNum)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetStatuses.take(3).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    val updated = activePatient.palmerChart.toMutableMap()
                                    updated[selectedToothKey!!] = preset
                                    toothNote = preset
                                    onUpdatePalmer(updated)
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetStatuses.drop(3).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    val updated = activePatient.palmerChart.toMutableMap()
                                    if (preset.contains("پاک")) {
                                        updated.remove(selectedToothKey!!)
                                        toothNote = ""
                                    } else {
                                        updated[selectedToothKey!!] = preset
                                        toothNote = preset
                                    }
                                    onUpdatePalmer(updated)
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientEditorDialog(
    existing: Patient?,
    doctors: List<String>,
    nextSuggestedFileNumber: String,
    onDismiss: () -> Unit,
    onSave: (Patient) -> Unit
) {
    var fileNumber by remember { mutableStateOf(existing?.fileNumber ?: nextSuggestedFileNumber) }
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var nationalId by remember { mutableStateOf(existing?.nationalId ?: "") }
    var birthDate by remember { mutableStateOf(existing?.birthDateJalali ?: "") }
    var gender by remember { mutableStateOf(existing?.gender ?: "FEMALE") }
    var doctor by remember { mutableStateOf(existing?.assignedDoctorName ?: doctors.first()) }
    var allergies by remember { mutableStateOf(existing?.allergies ?: "") }
    var notes by remember { mutableStateOf(existing?.medicalNotes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(if (existing == null) "ثبت پرونده بیمار جدید" else "ویرایش پرونده بیمار", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fileNumber,
                    onValueChange = { fileNumber = it },
                    label = { Text("شماره پرونده (قابل ویرایش دستی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("نام و نام خانوادگی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("patient_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره موبایل *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("patient_phone_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == "FEMALE", onClick = { gender = "FEMALE" }, label = { Text("خانم") })
                    FilterChip(selected = gender == "MALE", onClick = { gender = "MALE" }, label = { Text("آقا") })
                }
                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it },
                    label = { Text("کد ملی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text("تاریخ تولد شمسی (مثلاً 1368/05/12)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("پزشک معالج") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("حساسیت دارویی / بیماری زمینه‌ای") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت پزشکی پرونده") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (existing ?: Patient()).copy(
                            fileNumber = fileNumber.toLatinDigits(),
                            fullName = fullName,
                            phone = phone.toLatinDigits(),
                            nationalId = nationalId.toLatinDigits(),
                            birthDateJalali = birthDate.toLatinDigits(),
                            gender = gender,
                            assignedDoctorName = doctor,
                            allergies = allergies,
                            medicalNotes = notes
                        )
                    )
                },
                enabled = fullName.isNotBlank() && phone.length >= 4,
                modifier = Modifier.testTag("save_patient_button")
            ) {
                Text("ذخیره پرونده")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
fun TreatmentsScreen(
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val treatments by viewModel.treatments.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val services by viewModel.services.collectAsState()
    val staff by viewModel.staff.collectAsState()
    val activeStaff by viewModel.activeStaff.collectAsState()

    val sections = listOf("همه درمان‌ها", "طرح درمان", "در حال انجام", "ارسال لابراتوار", "تکمیل شده")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = AppModule.TREATMENTS.palette

    val filtered = remember(treatments, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        treatments.filter { t ->
            val matchQ = q.isEmpty() ||
                t.patientName.lowercase().contains(q) ||
                t.serviceName.lowercase().contains(q) ||
                t.doctorName.lowercase().contains(q)
            val matchSec = when (selectedSection) {
                1 -> t.stage == "PLANNING"
                2 -> t.stage == "IN_PROGRESS"
                3 -> t.stage == "LAB_SENT"
                4 -> t.stage == "COMPLETED"
                else -> true
            }
            matchQ && matchSec
        }
    }

    MinaModuleShell(
        title = AppModule.TREATMENTS.titleFa,
        subtitle = "ثبت کلینیکی با سیستم پالمر و تعرفه هوشمند",
        icon = iconForModule(AppModule.TREATMENTS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = "ثبت درمان"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.MedicalServices,
                title = "درمانی در این بخش ثبت نشده است",
                subtitle = "با انتخاب خدمت از لیست تعرفه‌ها، قیمت به‌صورت خودکار وارد شده و قابل تخفیف و ویرایش آنی است.",
                accentColor = palette.primary,
                actionLabel = "ثبت درمان جدید",
                onAction = { showAddDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tr ->
                    ExpandableClinicCard(
                        accentColor = palette.primary,
                        headerContent = {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(tr.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (tr.priceLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "قیمت قفل شده",
                                            tint = Color(0xFFD98A00),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${tr.patientName} • ${DentalLabels.palmerDisplay(tr.palmerQuadrant, tr.toothNumber)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInkSecondary
                                )
                            }
                        },
                        summaryContent = {
                            StagePipelineTrack(
                                stages = DentalLabels.treatmentStages,
                                currentStageCode = tr.stage,
                                accentColor = palette.primary,
                                onStageClick = { next -> viewModel.updateTreatmentStage(tr.id, next) }
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${tr.doctorName} • ${tr.jalaliDate.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                Text(tr.finalPrice.toTomanString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary)
                            }
                        },
                        expandedContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("تعرفه پایه: ${tr.basePrice.toTomanString()} | تخفیف: ${tr.discount.toTomanString()}", style = MaterialTheme.typography.bodySmall)
                                Text("هزینه لابراتوار: ${tr.labCost.toTomanString()} | دسته‌بندی: ${tr.serviceCategory}", style = MaterialTheme.typography.bodySmall)
                                if (tr.notes.isNotBlank()) {
                                    Text("توضیحات: ${tr.notes}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                }
                                if (activeStaff.canDeleteRecords || activeStaff.role == "MANAGER") {
                                    TextButton(
                                        onClick = { viewModel.deleteItem("treatments", tr.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFD81B48))
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("حذف درمان (ویژه مدیر)")
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        TreatmentEditorDialog(
            patients = patients,
            services = services,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = { showAddDialog = false },
            onSave = { tr ->
                viewModel.saveTreatment(tr) { showAddDialog = false }
            }
        )
    }
}

@Composable
private fun TreatmentEditorDialog(
    patients: List<Patient>,
    services: List<DentalServiceItem>,
    doctors: List<String>,
    onDismiss: () -> Unit,
    onSave: (TreatmentRecord) -> Unit
) {
    var selectedPatient by remember { mutableStateOf(patients.firstOrNull()) }
    var manualPatientName by remember { mutableStateOf(selectedPatient?.fullName ?: "") }
    var doctorName by remember { mutableStateOf(doctors.first()) }
    var quadrant by remember { mutableStateOf("UR") }
    var toothNum by remember { mutableIntStateOf(6) }
    var serviceCategory by remember { mutableStateOf(services.firstOrNull()?.category ?: "عمومی") }
    var serviceName by remember { mutableStateOf(services.firstOrNull()?.name ?: "") }
    var basePriceStr by remember { mutableStateOf((services.firstOrNull()?.defaultPrice ?: 0L).toString()) }
    var discountStr by remember { mutableStateOf("0") }
    var labCostStr by remember { mutableStateOf((services.firstOrNull()?.defaultLabCost ?: 0L).toString()) }
    var notes by remember { mutableStateOf("") }

    val basePrice = basePriceStr.toLatinDigits().toLongOrNull() ?: 0L
    val discount = discountStr.toLatinDigits().toLongOrNull() ?: 0L
    val finalPrice = (basePrice - discount).coerceAtLeast(0L)
    val labCost = labCostStr.toLatinDigits().toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت درمان با سیستم پالمر", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (patients.isNotEmpty()) {
                    Text("انتخاب بیمار:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        patients.take(3).forEach { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = {
                                    selectedPatient = p
                                    manualPatientName = p.fullName
                                },
                                label = { Text(p.fullName) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = manualPatientName,
                    onValueChange = { manualPatientName = it },
                    label = { Text("نام بیمار *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("پزشک معالج") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick service catalog auto-fill chips
                if (services.isNotEmpty()) {
                    Text("انتخاب سریع از تعرفه خدمات (قیمت خودکار):", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        services.take(5).forEach { srv ->
                            Surface(
                                onClick = {
                                    serviceCategory = srv.category
                                    serviceName = srv.name
                                    basePriceStr = srv.defaultPrice.toString()
                                    labCostStr = srv.defaultLabCost.toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (serviceName == srv.name) AppModule.TREATMENTS.palette.softTint else Color(0xFFF4F6FA)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(srv.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(srv.defaultPrice.toTomanString(), style = MaterialTheme.typography.labelSmall, color = AppModule.TREATMENTS.palette.primary)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = serviceName,
                    onValueChange = { serviceName = it },
                    label = { Text("عنوان درمان *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Palmer quadrant + tooth picker
                Text("موقعیت دندان (پالمر): ${DentalLabels.palmerDisplay(quadrant, toothNum.toLong())}", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UR" to "┘ بالا راست", "UL" to "└ بالا چپ", "LR" to "┐ پایین راست", "LL" to "┌ پایین چپ").forEach { (q, lbl) ->
                        FilterChip(selected = quadrant == q, onClick = { quadrant = q }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..8).forEach { n ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (toothNum == n) AppModule.TREATMENTS.palette.primary else Color(0xFFEDF0F7))
                                .clickable { toothNum = n },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n.toPersianDigits(), color = if (toothNum == n) Color.White else MinaInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = basePriceStr,
                        onValueChange = { basePriceStr = it },
                        label = { Text("قیمت (تومان)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text("تخفیف") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = labCostStr,
                    onValueChange = { labCostStr = it },
                    label = { Text("هزینه لابراتوار (تومان)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "مبلغ نهایی قابل پرداخت: ${finalPrice.toTomanString()}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppModule.TREATMENTS.palette.primary
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("شرح کلینیکی") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        TreatmentRecord(
                            patientId = selectedPatient?.id ?: "direct",
                            patientName = manualPatientName,
                            patientFileNumber = selectedPatient?.fileNumber ?: "",
                            doctorName = doctorName,
                            palmerQuadrant = quadrant,
                            toothNumber = toothNum.toLong(),
                            serviceCategory = serviceCategory,
                            serviceName = serviceName,
                            basePrice = basePrice,
                            discount = discount,
                            finalPrice = finalPrice,
                            labCost = labCost,
                            jalaliDate = JalaliCalendar.today().toIsoString(),
                            stage = "IN_PROGRESS",
                            notes = notes
                        )
                    )
                },
                enabled = manualPatientName.isNotBlank() && serviceName.isNotBlank()
            ) {
                Text("ثبت درمان")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
