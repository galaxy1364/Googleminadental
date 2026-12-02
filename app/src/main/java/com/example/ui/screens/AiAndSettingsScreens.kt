package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.viewmodel.AiResponseState
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.ClinicViewModel

@Composable
fun AiAssistantScreen(
    clinicViewModel: ClinicViewModel,
    aiViewModel: AiViewModel,
    onBack: () -> Unit
) {
    val messages by aiViewModel.messages.collectAsState()
    val aiState by aiViewModel.state.collectAsState()
    val patients by clinicViewModel.patients.collectAsState()
    val appointments by clinicViewModel.appointments.collectAsState()
    val labOrders by clinicViewModel.labOrders.collectAsState()
    val implants by clinicViewModel.implants.collectAsState()
    val financials by clinicViewModel.financials.collectAsState()
    val inventory by clinicViewModel.inventory.collectAsState()

    val sections = listOf("گفتگوی هوشمند", "طرح درمان پالمر", "تحلیل مالی مطب", "نگارش پیامک بیمار")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var promptInput by remember { mutableStateOf("") }

    val palette = AppModule.AI_ASSISTANT.palette

    val clinicContext = remember(patients, appointments, labOrders, implants, financials, inventory) {
        "تعداد بیماران: ${patients.size} | نوبت‌ها: ${appointments.size} | کارهای لابراتوار فعال: ${labOrders.count { it.stage != "DELIVERED" }} | ایمپلنت‌های فعال: ${implants.count { it.stage != "DELIVERED" }} | کل مانده بدهی: ${financials.sumOf { it.remainingAmount }} تومان | اقلام کمبود انبار: ${inventory.count { it.lowStock }}"
    }

    val quickPrompts = listOf(
        "گزارش مدیریتی امروز مطب را خلاصه و تحلیل کن",
        "طرح درمان مرحله‌به‌مرحله برای ایمپلنت دندان 6 پایین چپ (LL-6) بده",
        "یک پیامک مودبانه یادآوری سررسید چک صیادی و نوبت پیگیری بنویس",
        "توصیه‌های مراقبت پس از جراحی ایمپلنت برای ارسال به بیمار"
    )

    MinaModuleShell(
        title = AppModule.AI_ASSISTANT.titleFa,
        subtitle = "دستیار بالینی و مدیریتی هوشمند مینادنتال",
        icon = iconForModule(AppModule.AI_ASSISTANT),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { idx ->
            selectedSection = idx
            if (idx in 1..3) {
                promptInput = when (idx) {
                    1 -> "طرح درمان کامل با سیستم پالمر برای دندان UR-6 با پوسیدگی عمیق پیشنهاد بده"
                    2 -> "با توجه به آمار فعلی مطب، چه اقداماتی برای وصول مطالبات و مدیریت لابراتوار پیشنهاد می‌کنی؟"
                    else -> "یک پیامک صمیمی یادآوری نوبت فردا و مراقبت پس از درمان برای بیمار کلینیک مینادنتال بنویس"
                }
            }
        },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        ) {
            // Quick prompt chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { preset ->
                    AssistChip(
                        onClick = {
                            aiViewModel.sendPrompt(preset, clinicContext)
                        },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Messages List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val visibleMsgs = if (searchQuery.isBlank()) messages
                else messages.filter { it.text.contains(searchQuery, ignoreCase = true) }

                items(visibleMsgs, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (msg.fromUser) palette.primary else Color.White.copy(alpha = 0.95f),
                            border = if (msg.fromUser) null else BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.fromUser) Color.White else MinaInk,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                when (val s = aiState) {
                    is AiResponseState.Loading -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("در حال تحلیل هوشمند...", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                            }
                        }
                    }
                    is AiResponseState.Streaming -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White.copy(alpha = 0.95f),
                                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.widthIn(max = 310.dp)
                                ) {
                                    Text(
                                        text = s.partialText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MinaInk,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    is AiResponseState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFFFEBEE),
                                border = BorderStroke(1.dp, Color(0xFFD32F2F))
                            ) {
                                Text(
                                    text = s.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB71C1C),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    AiResponseState.Idle -> Unit
                }
            }

            // Input bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f)),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = { Text("سوال بالینی، طرح درمان یا درخواست مدیریتی...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                    )
                    IconButton(
                        onClick = {
                            val q = promptInput
                            promptInput = ""
                            aiViewModel.sendPrompt(q, clinicContext)
                        },
                        enabled = promptInput.isNotBlank() && aiState !is AiResponseState.Loading,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                            .testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: ClinicViewModel,
    initialSectionIndex: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsState()
    val services by viewModel.services.collectAsState()
    val staff by viewModel.staff.collectAsState()
    val activeStaff by viewModel.activeStaff.collectAsState()

    val sections = listOf("تعرفه خدمات", "پرسنل و دسترسی", "بک‌آپ و بازیابی")
    var selectedSection by remember(initialSectionIndex) { mutableIntStateOf(initialSectionIndex.coerceIn(0, 2)) }
    var searchQuery by remember { mutableStateOf("") }
    var showServiceDialog by remember { mutableStateOf(false) }
    var showStaffDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(context, uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreBackupFromUri(context, uri)
    }

    val palette = AppModule.SETTINGS.palette

    MinaModuleShell(
        title = AppModule.SETTINGS.titleFa,
        subtitle = "تعرفه‌ها، مدیریت پرسنل، سطح دسترسی و بک‌آپ ابری/درایو",
        icon = iconForModule(AppModule.SETTINGS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = when (selectedSection) {
            0 -> ({ showServiceDialog = true })
            1 -> ({ showStaffDialog = true })
            else -> null
        },
        addLabel = if (selectedSection == 0) "خدمت جدید" else "پرسنل جدید"
    ) {
        when (selectedSection) {
            0 -> {
                // Categorized Dental Services & Tariffs
                val filteredSrv = services.filter {
                    searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.category.contains(searchQuery, true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSrv, key = { it.id }) { srv ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(srv.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${srv.category} • لابراتوار: ${srv.defaultLabCost.toTomanString()}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(srv.defaultPrice.toTomanString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary)
                                    if (activeStaff.role == "MANAGER") {
                                        TextButton(
                                            onClick = { viewModel.deleteItem("services", srv.id) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("حذف", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD81B48))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Staff, Gmail, Phone, PIN, Revenue-Share Model, RBAC
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(staff, key = { it.id }) { member ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Surface(shape = RoundedCornerShape(10.dp), color = palette.softTint) {
                                        Text(
                                            DentalLabels.labelFor(DentalLabels.staffRoles, member.role),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("جیمیل: ${member.email} | موبایل: ${member.phone.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                Text(
                                    "سهم‌بندی: ${DentalLabels.labelFor(DentalLabels.compensationModels, member.compensationModel)} (${member.commissionPercent.toPersianDigits()}٪)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.primary
                                )
                                Text(
                                    "دسترسی‌ها: ویرایش قیمت=${if (member.canEditPrices) "بله" else "خیر"} • حذف=${if (member.canDeleteRecords) "بله" else "خیر"} • مالی=${if (member.canViewFinancials) "بله" else "خیر"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MinaInkSecondary
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                // Cloud Realtime Sync + Local / Google Drive JSON Backup & Restore
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("همگام‌سازی ابری آنی (Firebase Cloud)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                                Text(
                                    "کلیه اطلاعات بیماران، درمان‌ها، چک‌ها و نوبت‌ها به‌صورت لحظه‌ای در فضای ابری امن ذخیره شده و بین تمام دستگاه‌های مطب همگام‌سازی می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInkSecondary
                                )
                                Text("آخرین بک‌آپ دستی/درایو: ${profile?.lastBackupJalali?.ifBlank { "هنوز گرفته نشده" }}", style = MaterialTheme.typography.labelMedium, color = MinaInk)

                                Text("زمان‌بندی بک‌آپ خودکار:", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("REALTIME" to "آنی", "DAILY" to "روزانه", "WEEKLY" to "هفتگی", "MANUAL" to "دستی").forEach { (code, lbl) ->
                                        FilterChip(
                                            selected = (profile?.backupSchedule ?: "REALTIME") == code,
                                            onClick = { viewModel.updateBackupSchedule(code) },
                                            label = { Text(lbl) }
                                        )
                                    }
                                }

                                HorizontalDivider()

                                Button(
                                    onClick = {
                                        val fileName = "MinaDental_Backup_${JalaliCalendar.today().toIsoString().replace("/", "-")}.json"
                                        exportLauncher.launch(fileName)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("ذخیره بک‌آپ کامل (حافظه گوشی یا گوگل درایو)")
                                }

                                OutlinedButton(
                                    onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("بازیابی اطلاعات از فایل بک‌آپ")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showServiceDialog) {
        ServiceCatalogDialog(
            onDismiss = { showServiceDialog = false },
            onSave = { srv -> viewModel.saveServiceItem(srv) { showServiceDialog = false } }
        )
    }

    if (showStaffDialog) {
        StaffEditorDialog(
            onDismiss = { showStaffDialog = false },
            onSave = { m -> viewModel.saveStaff(m) { showStaffDialog = false } }
        )
    }
}

@Composable
private fun ServiceCatalogDialog(
    onDismiss: () -> Unit,
    onSave: (DentalServiceItem) -> Unit
) {
    var category by remember { mutableStateOf("ترمیمی و زیبایی") }
    var name by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var labStr by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("افزودن خدمت به تعرفه مطب", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("دسته‌بندی (ایمپلنت، ریشه، پروتز...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام خدمت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("قیمت پایه (تومان)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = labStr, onValueChange = { labStr = it }, label = { Text("هزینه پیش‌فرض لابراتوار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DentalServiceItem(
                            category = category,
                            name = name,
                            defaultPrice = priceStr.toLatinDigits().toLongOrNull() ?: 0L,
                            defaultLabCost = labStr.toLatinDigits().toLongOrNull() ?: 0L,
                            defaultDurationMinutes = 30L,
                            active = true
                        )
                    )
                },
                enabled = name.isNotBlank() && category.isNotBlank()
            ) { Text("ثبت تعرفه") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun StaffEditorDialog(
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("DOCTOR") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("1234") }
    var compModel by remember { mutableStateOf("HALF_AFTER_LAB") }
    var pctStr by remember { mutableStateOf("50") }
    var fixedStr by remember { mutableStateOf("0") }
    var canEditPrices by remember { mutableStateOf(false) }
    var canDelete by remember { mutableStateOf(false) }
    var canViewFin by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("افزودن پرسنل و تعیین دسترسی", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("DOCTOR" to "پزشک", "SECRETARY" to "منشی", "ASSISTANT" to "دستیار").forEach { (code, lbl) ->
                        FilterChip(selected = role == code, onClick = {
                            role = code
                            if (code == "SECRETARY") {
                                canEditPrices = false
                                canDelete = false
                            }
                        }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("جیمیل کاربر *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره موبایل *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pinCode, onValueChange = { pinCode = it }, label = { Text("رمز عبور ۴ رقمی") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (role == "DOCTOR") {
                    Text("مدل سهم‌بندی پزشک:", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DentalLabels.compensationModels.forEach { (code, lbl) ->
                            FilterChip(selected = compModel == code, onClick = { compModel = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pctStr, onValueChange = { pctStr = it }, label = { Text("درصد (۰-۱۰۰)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = fixedStr, onValueChange = { fixedStr = it }, label = { Text("مبلغ ثابت هر درمان") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = canEditPrices, onCheckedChange = { canEditPrices = it })
                    Text("اجازه ویرایش قیمت ثبت‌شده", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = canDelete, onCheckedChange = { canDelete = it })
                    Text("اجازه حذف پرونده/رکورد", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = canViewFin, onCheckedChange = { canViewFin = it })
                    Text("مشاهده گزارشات مالی", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StaffMember(
                            fullName = fullName,
                            role = role,
                            email = email,
                            phone = phone.toLatinDigits(),
                            pinCode = pinCode.toLatinDigits(),
                            compensationModel = compModel,
                            commissionPercent = pctStr.toLatinDigits().toLongOrNull() ?: 50L,
                            fixedFeeAmount = fixedStr.toLatinDigits().toLongOrNull() ?: 0L,
                            canEditPrices = canEditPrices,
                            canDeleteRecords = canDelete,
                            canViewFinancials = canViewFin,
                            canManageStaff = false,
                            active = true
                        )
                    )
                },
                enabled = fullName.isNotBlank() && email.contains("@") && phone.length >= 4
            ) { Text("ثبت پرسنل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
