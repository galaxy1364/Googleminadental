package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.MinaHaptics
import com.example.util.toLatinDigits
import com.example.util.toPersianDigits
import com.example.util.toTomanString
import com.example.viewmodel.ClinicViewModel

@Composable
fun PersianCalendarScreen(
    viewModel: ClinicViewModel,
    onBack: (() -> Unit)? = null,
    onOpenModule: (AppModule) -> Unit
) {
    val appointments by viewModel.appointments.collectAsState()
    val financials by viewModel.financials.collectAsState()
    val labOrders by viewModel.labOrders.collectAsState()
    val implants by viewModel.implants.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()

    val view = LocalView.current
    val today = remember { JalaliCalendar.today() }
    var displayedYear by remember { mutableIntStateOf(today.year) }
    var displayedMonth by remember { mutableIntStateOf(today.month) }
    var selectedDate by remember { mutableStateOf(today) }

    val sections = listOf("تقویم جامع", "نوبت‌های روز", "چک و اقساط", "لابراتوار و ایمپلنت")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showQuickAddAppt by remember { mutableStateOf(false) }

    val palette = AppModule.CALENDAR.palette
    val selectedIso = selectedDate.toIsoString()

    val dayAppointments = appointments.filter { it.jalaliDate == selectedIso }
    val dayFinancials = financials.filter { it.dueDateJalali == selectedIso }
    val dayLabs = labOrders.filter { it.dueDateJalali == selectedIso || it.sendDateJalali == selectedIso }
    val dayImplants = implants.filter {
        it.surgeryDateJalali == selectedIso || it.healingDateJalali == selectedIso ||
            it.impressionDateJalali == selectedIso || it.deliveryDateJalali == selectedIso
    }
    val dayReminders = reminders.filter { it.targetDateJalali == selectedIso }

    MinaModuleShell(
        title = AppModule.CALENDAR.titleFa,
        subtitle = selectedDate.toPersianDisplay(),
        icon = iconForModule(AppModule.CALENDAR),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showQuickAddAppt = true },
        addLabel = "ثبت در این روز"
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month Grid Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.24f)),
                    shadowElevation = 3.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Month Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                MinaHaptics.selectionTick(view)
                                if (displayedMonth == 1) {
                                    displayedMonth = 12; displayedYear--
                                } else displayedMonth--
                            }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "ماه قبل", tint = palette.primary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${JalaliCalendar.monthName(displayedMonth)} ${displayedYear.toPersianDigits()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MinaInk
                                )
                                TextButton(onClick = {
                                    MinaHaptics.tapKey(view)
                                    displayedYear = today.year
                                    displayedMonth = today.month
                                    selectedDate = today
                                }, contentPadding = PaddingValues(0.dp)) {
                                    Text("برو به امروز", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                }
                            }
                            IconButton(onClick = {
                                MinaHaptics.selectionTick(view)
                                if (displayedMonth == 12) {
                                    displayedMonth = 1; displayedYear++
                                } else displayedMonth++
                            }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد", tint = palette.primary)
                            }
                        }

                        // Weekdays Row (شنبه تا جمعه)
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            JalaliCalendar.weekDayShortNames.forEachIndexed { idx, w ->
                                Text(
                                    text = w,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 6) Color(0xFFD81B48) else MinaInkSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val firstWeekday = JalaliCalendar.firstDayOfMonthWeekday(displayedYear, displayedMonth)
                        val daysCount = JalaliCalendar.daysInMonth(displayedYear, displayedMonth)
                        val totalCells = ((firstWeekday + daysCount + 6) / 7) * 7
                        val cells = (0 until totalCells).map { idx ->
                            val d = idx - firstWeekday + 1
                            if (d in 1..daysCount) JalaliDate(displayedYear, displayedMonth, d) else null
                        }

                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                week.forEachIndexed { colIdx, date ->
                                    if (date == null) {
                                        Spacer(modifier = Modifier.weight(1f).height(44.dp))
                                    } else {
                                        val iso = date.toIsoString()
                                        val isSelected = date == selectedDate
                                        val isToday = date == today
                                        val hasAppt = appointments.any { it.jalaliDate == iso }
                                        val hasFin = financials.any { it.dueDateJalali == iso }
                                        val hasLabOrImp = labOrders.any { it.dueDateJalali == iso } || implants.any { it.surgeryDateJalali == iso || it.healingDateJalali == iso }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(
                                                    when {
                                                        isSelected -> palette.primary
                                                        isToday -> palette.softTint
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    MinaHaptics.selectionTick(view)
                                                    selectedDate = date
                                                },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = date.day.toPersianDigits(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> Color.White
                                                    colIdx == 6 -> Color(0xFFD81B48)
                                                    else -> MinaInk
                                                }
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (hasAppt) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) Color.White else AppModule.APPOINTMENTS.palette.primary))
                                                if (hasFin) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) Color.White else AppModule.FINANCIALS.palette.primary))
                                                if (hasLabOrImp) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) Color.White else AppModule.LAB.palette.primary))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Cross-Module Launcher from Selected Jalali Day
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showQuickAddAppt = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ نوبت", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { onOpenModule(AppModule.FINANCIALS) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("چک و مالی", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { onOpenModule(AppModule.REMINDERS) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("یادآوری", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            item {
                Text(
                    text = "برنامه روز ${selectedDate.toPersianDisplay()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MinaInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (dayAppointments.isEmpty() && dayFinancials.isEmpty() && dayLabs.isEmpty() && dayImplants.isEmpty() && dayReminders.isEmpty()) {
                item {
                    EmptyModuleState(
                        icon = Icons.Rounded.EventNote,
                        title = "رویدادی برای این تاریخ ثبت نشده است",
                        subtitle = "برای ثبت نوبت بیمار در ${selectedDate.toPersianDisplay()} دکمه «ثبت در این روز» را بزنید.",
                        accentColor = palette.primary,
                        actionLabel = "ثبت نوبت در این روز",
                        onAction = { showQuickAddAppt = true }
                    )
                }
            }

            if (selectedSection == 0 || selectedSection == 1) {
                items(dayAppointments, key = { "a_${it.id}" }) { appt ->
                    CalendarEventRow(
                        badge = "نوبت ${appt.timeSlot.toPersianDigits()}",
                        title = "${appt.patientName} — ${appt.serviceTitle}",
                        subtitle = "${appt.doctorName} • وضعیت: ${DentalLabels.labelFor(DentalLabels.appointmentStatuses, appt.status)}",
                        color = AppModule.APPOINTMENTS.palette.primary
                    )
                }
            }
            if (selectedSection == 0 || selectedSection == 2) {
                items(dayFinancials, key = { "f_${it.id}" }) { fin ->
                    CalendarEventRow(
                        badge = DentalLabels.labelFor(DentalLabels.paymentTypes, fin.paymentType),
                        title = "${fin.patientName} — ${fin.totalAmount.toTomanString()}",
                        subtitle = "مانده: ${fin.remainingAmount.toTomanString()} | ${fin.treatmentSummary}",
                        color = AppModule.FINANCIALS.palette.primary
                    )
                }
            }
            if (selectedSection == 0 || selectedSection == 3) {
                items(dayLabs, key = { "l_${it.id}" }) { lab ->
                    CalendarEventRow(
                        badge = "لابراتوار",
                        title = "${lab.patientName} — ${lab.prosthesisType}",
                        subtitle = "${lab.labName} • مرحله: ${DentalLabels.labelFor(DentalLabels.labStages, lab.stage)}",
                        color = AppModule.LAB.palette.primary
                    )
                }
                items(dayImplants, key = { "i_${it.id}" }) { imp ->
                    CalendarEventRow(
                        badge = "ایمپلنت",
                        title = "${imp.patientName} — ${imp.brandSystem} (${imp.palmerTooth})",
                        subtitle = "مرحله: ${DentalLabels.labelFor(DentalLabels.implantStages, imp.stage)}",
                        color = AppModule.IMPLANTS.palette.primary
                    )
                }
            }
            if (selectedSection == 0) {
                items(dayReminders, key = { "r_${it.id}" }) { rem ->
                    CalendarEventRow(
                        badge = "یادآوری",
                        title = rem.title,
                        subtitle = rem.description.ifBlank { DentalLabels.labelFor(DentalLabels.reminderCategories, rem.category) },
                        color = AppModule.REMINDERS.palette.primary
                    )
                }
            }
        }
    }

    if (showQuickAddAppt) {
        AppointmentEditorDialog(
            initialDate = selectedIso,
            prefillPhone = "",
            prefillPatient = null,
            patients = patients,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = { showQuickAddAppt = false },
            onSave = { appt -> viewModel.saveAppointment(appt) { showQuickAddAppt = false } }
        )
    }
}

@Composable
private fun CalendarEventRow(
    badge: String,
    title: String,
    subtitle: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = color) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MinaInk)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
            }
        }
    }
}

@Composable
fun AppointmentsScreen(
    viewModel: ClinicViewModel,
    prefillPhone: String = "",
    prefillPatient: Patient? = null,
    onConsumedPrefill: () -> Unit = {},
    onBack: () -> Unit
) {
    val appointments by viewModel.appointments.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()

    val sections = listOf("همه نوبت‌ها", "امروز", "رزرو و تأیید", "روی یونیت", "انجام شده")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(prefillPhone.isNotBlank() || prefillPatient != null) }

    val palette = AppModule.APPOINTMENTS.palette
    val todayIso = remember { JalaliCalendar.today().toIsoString() }

    val filtered = remember(appointments, selectedSection, searchQuery, todayIso) {
        val q = searchQuery.trim().lowercase()
        appointments.filter { a ->
            val matchQ = q.isEmpty() ||
                a.patientName.lowercase().contains(q) ||
                a.patientPhone.contains(q) ||
                a.serviceTitle.lowercase().contains(q)
            val matchS = when (selectedSection) {
                1 -> a.jalaliDate == todayIso
                2 -> a.status == "SCHEDULED" || a.status == "CONFIRMED"
                3 -> a.status == "IN_CHAIR"
                4 -> a.status == "COMPLETED"
                else -> true
            }
            matchQ && matchS
        }.sortedByDescending { it.jalaliDate + it.timeSlot }
    }

    MinaModuleShell(
        title = AppModule.APPOINTMENTS.titleFa,
        subtitle = "نوبت‌دهی هوشمند متصل به تقویم شمسی",
        icon = iconForModule(AppModule.APPOINTMENTS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showDialog = true },
        addLabel = "نوبت جدید"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.EventAvailable,
                title = "نوبتی در این فیلتر وجود ندارد",
                subtitle = "برای ثبت نوبت جدید بیمار، دکمه بالا را لمس کنید.",
                accentColor = palette.primary,
                actionLabel = "ثبت نوبت جدید",
                onAction = { showDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { appt ->
                    ExpandableClinicCard(
                        accentColor = palette.primary,
                        headerContent = {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appt.patientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${appt.jalaliDate.toPersianDigits()} ساعت ${appt.timeSlot.toPersianDigits()} • ${appt.serviceTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInkSecondary
                                )
                            }
                        },
                        summaryContent = {
                            StagePipelineTrack(
                                stages = DentalLabels.appointmentStatuses.take(4),
                                currentStageCode = appt.status,
                                accentColor = palette.primary,
                                onStageClick = { next -> viewModel.updateAppointmentStatus(appt.id, next) }
                            )
                        },
                        expandedContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("پزشک: ${appt.doctorName} | تلفن: ${appt.patientPhone.toPersianDigits()}", style = MaterialTheme.typography.bodySmall)
                                Text("مدت ویزیت: ${appt.durationMinutes.toPersianDigits()} دقیقه | یادآوری ${appt.reminderDaysBefore.toPersianDigits()} روز قبل", style = MaterialTheme.typography.bodySmall)
                                if (appt.notes.isNotBlank()) Text("یادداشت: ${appt.notes}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                OutlinedButton(
                                    onClick = { viewModel.deleteItem("appointments", appt.id) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("حذف نوبت", color = Color(0xFFD81B48))
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        AppointmentEditorDialog(
            initialDate = todayIso,
            prefillPhone = prefillPhone,
            prefillPatient = prefillPatient,
            patients = patients,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }.map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            onDismiss = {
                showDialog = false
                onConsumedPrefill()
            },
            onSave = { appt ->
                viewModel.saveAppointment(appt) {
                    showDialog = false
                    onConsumedPrefill()
                }
            }
        )
    }
}

@Composable
fun AppointmentEditorDialog(
    initialDate: String,
    prefillPhone: String,
    prefillPatient: Patient?,
    patients: List<Patient>,
    doctors: List<String>,
    onDismiss: () -> Unit,
    onSave: (Appointment) -> Unit
) {
    var patientName by remember { mutableStateOf(prefillPatient?.fullName ?: patients.firstOrNull()?.fullName ?: "") }
    var patientId by remember { mutableStateOf(prefillPatient?.id ?: patients.firstOrNull()?.id ?: "walkin") }
    var patientPhone by remember { mutableStateOf(prefillPhone.ifBlank { prefillPatient?.phone ?: "" }) }
    var doctorName by remember { mutableStateOf(doctors.first()) }
    var dateJalali by remember { mutableStateOf(initialDate) }
    var timeSlot by remember { mutableStateOf("10:30") }
    var serviceTitle by remember { mutableStateOf("ویزیت و معاینه") }
    var reminderDays by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت نوبت جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("نام بیمار *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = patientPhone, onValueChange = { patientPhone = it }, label = { Text("شماره تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = doctorName, onValueChange = { doctorName = it }, label = { Text("پزشک") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateJalali, onValueChange = { dateJalali = it }, label = { Text("تاریخ شمسی") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = timeSlot, onValueChange = { timeSlot = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = serviceTitle, onValueChange = { serviceTitle = it }, label = { Text("علت مراجعه / درمان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reminderDays, onValueChange = { reminderDays = it }, label = { Text("یادآوری چند روز قبل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("یادداشت") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Appointment(
                            patientId = patientId,
                            patientName = patientName,
                            patientPhone = patientPhone.toLatinDigits(),
                            doctorName = doctorName,
                            jalaliDate = dateJalali.toLatinDigits(),
                            timeSlot = timeSlot.toLatinDigits(),
                            durationMinutes = 30L,
                            serviceTitle = serviceTitle,
                            status = "SCHEDULED",
                            notes = notes,
                            reminderDaysBefore = reminderDays.toLatinDigits().toLongOrNull() ?: 1L
                        )
                    )
                },
                enabled = patientName.isNotBlank()
            ) { Text("ثبت نوبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
