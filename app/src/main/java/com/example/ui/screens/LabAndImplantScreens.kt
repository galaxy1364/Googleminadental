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
fun LabScreen(
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val orders by viewModel.labOrders.collectAsState()
    val labsDir by viewModel.labsDirectory.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()

    val sections = listOf(
        "همه کارها",
        "ارسالی",
        "دریافتی و پرو",
        "تحویل‌شده",
        "لیست لابراتوارها",
        "تنظیم یادآوری"
    )
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showOrderDialog by remember { mutableStateOf(false) }
    var showLabDirDialog by remember { mutableStateOf(false) }

    val palette = AppModule.LAB.palette

    val filteredOrders = remember(orders, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        orders.filter { o ->
            val matchQ = q.isEmpty() ||
                o.patientName.lowercase().contains(q) ||
                o.labName.lowercase().contains(q) ||
                o.prosthesisType.lowercase().contains(q)
            val matchS = when (selectedSection) {
                1 -> o.stage == "ORDERED" || o.stage == "SENT"
                2 -> o.stage == "TRY_IN" || o.stage == "RECEIVED"
                3 -> o.stage == "DELIVERED"
                else -> true
            }
            matchQ && matchS
        }
    }

    MinaModuleShell(
        title = AppModule.LAB.titleFa,
        subtitle = "رفت و برگشت پروتز ثابت و متحرک با خط روند زنده",
        icon = iconForModule(AppModule.LAB),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = {
            if (selectedSection == 4) showLabDirDialog = true else showOrderDialog = true
        },
        addLabel = if (selectedSection == 4) "لابراتوار جدید" else "ثبت سفارش"
    ) {
        when (selectedSection) {
            4 -> {
                // Inline Lab Directory (Fixed / Removable / Both)
                if (labsDir.isEmpty()) {
                    EmptyModuleState(
                        icon = Icons.Rounded.Storefront,
                        title = "لیست لابراتوارهای همکار خالی است",
                        subtitle = "لابراتوارهای پروتز ثابت و متحرک طرف قرارداد را تعریف کنید تا در سفارش‌ها انتخاب شوند.",
                        accentColor = palette.primary,
                        actionLabel = "افزودن لابراتوار",
                        onAction = { showLabDirDialog = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(labsDir, key = { it.id }) { lab ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lab.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        val specFa = when (lab.specialty) {
                                            "FIXED" -> "پروتز ثابت"
                                            "REMOVABLE" -> "پروتز متحرک"
                                            else -> "ثابت و متحرک"
                                        }
                                        Text("$specFa • تلفن: ${lab.phone.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                        if (lab.contactPerson.isNotBlank()) {
                                            Text("مسئول فنی: ${lab.contactPerson} • تحویل میانگین ${lab.avgTurnaroundDays.toPersianDigits()} روز", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteItem("labs", lab.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = Color(0xFFD81B48))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            5 -> {
                // Inline Lab Send/Receive Reminders View
                val activeWithReminders = orders.filter { it.stage != "DELIVERED" }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("یادآوری خودکار ارسال و دریافت لابراتوار", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary)
                                Text(
                                    text = "برای هر سفارش لابراتوار، سیستم به‌صورت خودکار چند روز قبل از موعد تحویل در پنل اعلان‌ها هشدار می‌دهد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInkSecondary
                                )
                            }
                        }
                    }
                    items(activeWithReminders, key = { it.id }) { o ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.94f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${o.patientName} — ${o.prosthesisType}", fontWeight = FontWeight.Bold)
                                    Text("موعد دریافت: ${o.dueDateJalali.toPersianDigits()} (یادآوری ${o.reminderDaysBefore.toPersianDigits()} روز قبل)", style = MaterialTheme.typography.bodySmall, color = palette.primary)
                                }
                                FilledTonalButton(onClick = { viewModel.advanceLabStage(o) }) {
                                    Text("مرحله بعد")
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (filteredOrders.isEmpty()) {
                    EmptyModuleState(
                        icon = Icons.Rounded.Biotech,
                        title = "سفارش لابراتواری ثبت نشده است",
                        subtitle = "ارسال و دریافت روکش، لمینت، پست و پروتز متحرک را با شماره دندان پالمر و یادآوری پیگیری کنید.",
                        accentColor = palette.primary,
                        actionLabel = "ثبت سفارش لابراتوار",
                        onAction = { showOrderDialog = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredOrders, key = { it.id }) { order ->
                            ExpandableClinicCard(
                                accentColor = palette.primary,
                                headerContent = {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(order.patientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Surface(shape = RoundedCornerShape(8.dp), color = palette.softTint) {
                                                Text(
                                                    text = if (order.labType == "FIXED") "ثابت" else "متحرک",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.primary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${order.prosthesisType} • دندان ${order.palmerTooth} • ${order.labName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MinaInkSecondary
                                        )
                                    }
                                },
                                summaryContent = {
                                    StagePipelineTrack(
                                        stages = DentalLabels.labStages,
                                        currentStageCode = order.stage,
                                        accentColor = palette.primary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("ارسال: ${order.sendDateJalali.toPersianDigits()} | تحویل: ${order.dueDateJalali.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                        Text(order.cost.toTomanString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                                    }
                                },
                                expandedContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("پزشک: ${order.doctorName} | رنگ (Shade): ${order.shade.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                                        if (order.receiveDateJalali.isNotBlank()) {
                                            Text("تاریخ دریافت واقعی: ${order.receiveDateJalali.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF00A878))
                                        }
                                        if (order.notes.isNotBlank()) {
                                            Text("یادداشت: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (order.stage != "DELIVERED") {
                                                Button(
                                                    onClick = { viewModel.advanceLabStage(order) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.DoubleArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ثبت مرحله بعد")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.deleteItem("labOrders", order.id) },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("حذف", color = Color(0xFFD81B48))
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
    }

    if (showOrderDialog) {
        LabOrderDialog(
            patients = patients,
            labsDir = labsDir,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = { showOrderDialog = false },
            onSave = { order -> viewModel.saveLabOrder(order) { showOrderDialog = false } }
        )
    }

    if (showLabDirDialog) {
        LabDirectoryDialog(
            onDismiss = { showLabDirDialog = false },
            onSave = { lab -> viewModel.saveLabDirectory(lab) { showLabDirDialog = false } }
        )
    }
}

@Composable
private fun LabOrderDialog(
    patients: List<Patient>,
    labsDir: List<DentalLabDirectory>,
    doctors: List<String>,
    onDismiss: () -> Unit,
    onSave: (LabOrder) -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var patientName by remember { mutableStateOf(patients.firstOrNull()?.fullName ?: "") }
    var selectedPatientId by remember { mutableStateOf(patients.firstOrNull()?.id ?: "direct") }
    var doctorName by remember { mutableStateOf(doctors.first()) }
    var labName by remember { mutableStateOf(labsDir.firstOrNull()?.name ?: "") }
    var labType by remember { mutableStateOf("FIXED") }
    var prosthesisType by remember { mutableStateOf("روکش زیرکونیا") }
    var palmerTooth by remember { mutableStateOf("UR-6") }
    var shade by remember { mutableStateOf("A2") }
    var sendDate by remember { mutableStateOf(today.toIsoString()) }
    var dueDate by remember { mutableStateOf(JalaliCalendar.addDays(today, 5).toIsoString()) }
    var costStr by remember { mutableStateOf("2200000") }
    var reminderDaysStr by remember { mutableStateOf("2") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت سفارش لابراتوار", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("نام بیمار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = labName, onValueChange = { labName = it }, label = { Text("نام لابراتوار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = labType == "FIXED", onClick = { labType = "FIXED" }, label = { Text("پروتز ثابت") })
                    FilterChip(selected = labType == "REMOVABLE", onClick = { labType = "REMOVABLE" }, label = { Text("پروتز متحرک") })
                }
                OutlinedTextField(value = prosthesisType, onValueChange = { prosthesisType = it }, label = { Text("نوع کار (روکش، لمینت، دست دندان)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = palmerTooth, onValueChange = { palmerTooth = it }, label = { Text("دندان پالمر") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = shade, onValueChange = { shade = it }, label = { Text("رنگ (Shade)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sendDate, onValueChange = { sendDate = it }, label = { Text("تاریخ ارسال") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("موعد دریافت") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = costStr, onValueChange = { costStr = it }, label = { Text("هزینه (تومان)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = reminderDaysStr, onValueChange = { reminderDaysStr = it }, label = { Text("یادآوری (روز قبل)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        LabOrder(
                            patientId = selectedPatientId,
                            patientName = patientName,
                            doctorName = doctorName,
                            labName = labName,
                            labType = labType,
                            prosthesisType = prosthesisType,
                            palmerTooth = palmerTooth,
                            shade = shade,
                            sendDateJalali = sendDate.toLatinDigits(),
                            dueDateJalali = dueDate.toLatinDigits(),
                            cost = costStr.toLatinDigits().toLongOrNull() ?: 0L,
                            stage = "SENT",
                            reminderDaysBefore = reminderDaysStr.toLatinDigits().toLongOrNull() ?: 2L
                        )
                    )
                },
                enabled = patientName.isNotBlank() && labName.isNotBlank()
            ) { Text("ثبت سفارش") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun LabDirectoryDialog(
    onDismiss: () -> Unit,
    onSave: (DentalLabDirectory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("BOTH") }
    var phone by remember { mutableStateOf("") }
    var contactPerson by remember { mutableStateOf("") }
    var daysStr by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("تعریف لابراتوار همکار", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام لابراتوار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = specialty == "FIXED", onClick = { specialty = "FIXED" }, label = { Text("ثابت") })
                    FilterChip(selected = specialty == "REMOVABLE", onClick = { specialty = "REMOVABLE" }, label = { Text("متحرک") })
                    FilterChip(selected = specialty == "BOTH", onClick = { specialty = "BOTH" }, label = { Text("هر دو") })
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن تماس *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPerson, onValueChange = { contactPerson = it }, label = { Text("مسئول فنی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = daysStr, onValueChange = { daysStr = it }, label = { Text("زمان تحویل میانگین (روز)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DentalLabDirectory(
                            name = name,
                            specialty = specialty,
                            phone = phone.toLatinDigits(),
                            contactPerson = contactPerson,
                            avgTurnaroundDays = daysStr.toLatinDigits().toLongOrNull() ?: 5L
                        )
                    )
                },
                enabled = name.isNotBlank() && phone.length >= 4
            ) { Text("ذخیره لابراتوار") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun ImplantScreen(
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val implants by viewModel.implants.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()

    val sections = listOf("همه ایمپلنت‌ها", "جراحی", "هیلینگ", "قالب‌گیری", "لابراتوار", "تحویل نهایی")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = AppModule.IMPLANTS.palette

    val filtered = remember(implants, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        implants.filter { imp ->
            val matchQ = q.isEmpty() ||
                imp.patientName.lowercase().contains(q) ||
                imp.brandSystem.lowercase().contains(q) ||
                imp.palmerTooth.lowercase().contains(q)
            val matchS = when (selectedSection) {
                1 -> imp.stage == "SURGERY"
                2 -> imp.stage == "HEALING"
                3 -> imp.stage == "IMPRESSION"
                4 -> imp.stage == "LAB_ORDER" || imp.stage == "RECEIVED"
                5 -> imp.stage == "DELIVERED"
                else -> true
            }
            matchQ && matchS
        }
    }

    MinaModuleShell(
        title = AppModule.IMPLANTS.titleFa,
        subtitle = "پیگیری هوشمند جراحی، هیلینگ، قالب‌گیری تا تحویل",
        icon = iconForModule(AppModule.IMPLANTS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = "ایمپلنت جدید"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.Hardware,
                title = "پرونده ایمپلنتی در این مرحله ثبت نشده است",
                subtitle = "تاریخ جراحی، هیلینگ، قالب‌گیری، ارسال به لابراتوار و تحویل روکش را با یادآوری دقیق مدیریت کنید.",
                accentColor = palette.primary,
                actionLabel = "ثبت کیس ایمپلنت",
                onAction = { showAddDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { imp ->
                    ExpandableClinicCard(
                        accentColor = palette.primary,
                        headerContent = {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${imp.patientName} • دندان ${imp.palmerTooth}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${imp.brandSystem} (${imp.fixtureSize}) • ${imp.doctorName}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                            }
                        },
                        summaryContent = {
                            StagePipelineTrack(
                                stages = DentalLabels.implantStages,
                                currentStageCode = imp.stage,
                                accentColor = palette.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("جراحی: ${imp.surgeryDateJalali.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MinaInkSecondary)
                                Text(imp.totalCost.toTomanString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                            }
                        },
                        expandedContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("تاریخ هیلینگ: ${imp.healingDateJalali.ifBlank { "تعیین نشده" }.toPersianDigits()}", style = MaterialTheme.typography.bodySmall)
                                Text("تاریخ قالب‌گیری: ${imp.impressionDateJalali.ifBlank { "تعیین نشده" }.toPersianDigits()}", style = MaterialTheme.typography.bodySmall)
                                Text("سفارش لابراتوار: ${imp.labOrderDateJalali.ifBlank { "تعیین نشده" }.toPersianDigits()}", style = MaterialTheme.typography.bodySmall)
                                Text("تحویل نهایی: ${imp.deliveryDateJalali.ifBlank { "تعیین نشده" }.toPersianDigits()} | یادآوری ${imp.reminderDaysBefore.toPersianDigits()} روز قبل", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (imp.stage != "DELIVERED") {
                                        Button(
                                            onClick = { viewModel.advanceImplantStage(imp) },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("ارتقا به مرحله بعد")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.deleteItem("implants", imp.id) },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("حذف", color = Color(0xFFD81B48))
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
        ImplantEditorDialog(
            patients = patients,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = { showAddDialog = false },
            onSave = { imp -> viewModel.saveImplant(imp) { showAddDialog = false } }
        )
    }
}

@Composable
private fun ImplantEditorDialog(
    patients: List<Patient>,
    doctors: List<String>,
    onDismiss: () -> Unit,
    onSave: (ImplantCase) -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var patientName by remember { mutableStateOf(patients.firstOrNull()?.fullName ?: "") }
    var patientId by remember { mutableStateOf(patients.firstOrNull()?.id ?: "direct") }
    var doctorName by remember { mutableStateOf(doctors.first()) }
    var palmerTooth by remember { mutableStateOf("LL-6") }
    var brand by remember { mutableStateOf("Straumann") }
    var fixtureSize by remember { mutableStateOf("4.1x10mm") }
    var surgeryDate by remember { mutableStateOf(today.toIsoString()) }
    var healingDate by remember { mutableStateOf(JalaliCalendar.addDays(today, 90).toIsoString()) }
    var impressionDate by remember { mutableStateOf(JalaliCalendar.addDays(today, 105).toIsoString()) }
    var deliveryDate by remember { mutableStateOf(JalaliCalendar.addDays(today, 120).toIsoString()) }
    var costStr by remember { mutableStateOf("22000000") }
    var reminderDays by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت پرونده ایمپلنت", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("نام بیمار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = palmerTooth, onValueChange = { palmerTooth = it }, label = { Text("دندان پالمر") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("برند ایمپلنت") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = fixtureSize, onValueChange = { fixtureSize = it }, label = { Text("سایز فیکسچر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = surgeryDate, onValueChange = { surgeryDate = it }, label = { Text("تاریخ جراحی") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = healingDate, onValueChange = { healingDate = it }, label = { Text("تاریخ هیلینگ") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = impressionDate, onValueChange = { impressionDate = it }, label = { Text("تاریخ قالب‌گیری") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deliveryDate, onValueChange = { deliveryDate = it }, label = { Text("تحویل روکش") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = costStr, onValueChange = { costStr = it }, label = { Text("هزینه کل") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = reminderDays, onValueChange = { reminderDays = it }, label = { Text("یادآوری (روز قبل)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ImplantCase(
                            patientId = patientId,
                            patientName = patientName,
                            doctorName = doctorName,
                            palmerTooth = palmerTooth,
                            brandSystem = brand,
                            fixtureSize = fixtureSize,
                            surgeryDateJalali = surgeryDate.toLatinDigits(),
                            healingDateJalali = healingDate.toLatinDigits(),
                            impressionDateJalali = impressionDate.toLatinDigits(),
                            deliveryDateJalali = deliveryDate.toLatinDigits(),
                            stage = "SURGERY",
                            reminderDaysBefore = reminderDays.toLatinDigits().toLongOrNull() ?: 3L,
                            totalCost = costStr.toLatinDigits().toLongOrNull() ?: 0L
                        )
                    )
                },
                enabled = patientName.isNotBlank() && brand.isNotBlank()
            ) { Text("ثبت ایمپلنت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
