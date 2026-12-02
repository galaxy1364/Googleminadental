package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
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
fun RemindersScreen(
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val reminders by viewModel.reminders.collectAsState()
    val sections = listOf("همه یادآوری‌ها", "فوری و چک", "نوبت و پیگیری", "لابراتوار و ایمپلنت", "انجام‌شده")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = AppModule.REMINDERS.palette

    val filtered = remember(reminders, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        reminders.filter { r ->
            val matchQ = q.isEmpty() || r.title.lowercase().contains(q) || r.patientName.lowercase().contains(q)
            val matchS = when (selectedSection) {
                1 -> !r.completed && (r.category == "CHEQUE" || r.category == "DEBT" || r.priority == "URGENT")
                2 -> !r.completed && (r.category == "APPOINTMENT" || r.category == "FOLLOW_UP")
                3 -> !r.completed && (r.category == "LAB" || r.category == "IMPLANT")
                4 -> r.completed
                else -> !r.completed
            }
            matchQ && matchS
        }
    }

    MinaModuleShell(
        title = AppModule.REMINDERS.titleFa,
        subtitle = "یادآور چندروز قبل برای چک، بدهی، نوبت و ایمپلنت",
        icon = iconForModule(AppModule.REMINDERS),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = "یادآور جدید"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.AlarmOn,
                title = "یادآوری فعالی در این دسته نیست",
                subtitle = "برای تنظیم هشدار چند روز قبل بابت چک، بدهی، نوبت یا پیگیری بیمار دکمه بالا را بزنید.",
                accentColor = palette.primary,
                actionLabel = "ثبت یادآوری هوشمند",
                onAction = { showAddDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { rem ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(
                            1.dp,
                            if (rem.priority == "URGENT") Color(0xFFD81B48) else palette.primary.copy(alpha = 0.24f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = rem.completed,
                                onCheckedChange = { viewModel.toggleReminder(rem) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MinaInk)
                                Text(
                                    "${DentalLabels.labelFor(DentalLabels.reminderCategories, rem.category)} • موعد: ${rem.targetDateJalali.toPersianDigits()} (${rem.daysBefore.toPersianDigits()} روز قبل)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.primary
                                )
                                if (rem.description.isNotBlank()) {
                                    Text(rem.description, style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteItem("reminders", rem.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MinaInkSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ReminderEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { rem -> viewModel.saveReminder(rem) { showAddDialog = false } }
        )
    }
}

@Composable
private fun ReminderEditorDialog(
    onDismiss: () -> Unit,
    onSave: (ReminderItem) -> Unit
) {
    val today = remember { JalaliCalendar.today().toIsoString() }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CHEQUE") }
    var patientName by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf(today) }
    var daysBefore by remember { mutableStateOf("3") }
    var priority by remember { mutableStateOf("HIGH") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت یادآوری هوشمند", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان یادآوری *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("نام بیمار (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("دسته‌بندی:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DentalLabels.reminderCategories.take(3).forEach { (code, lbl) ->
                        FilterChip(selected = category == code, onClick = { category = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DentalLabels.reminderCategories.drop(3).take(3).forEach { (code, lbl) ->
                        FilterChip(selected = category == code, onClick = { category = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("تاریخ هدف شمسی") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = daysBefore, onValueChange = { daysBefore = it }, label = { Text("چند روز قبل؟") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NORMAL" to "عادی", "HIGH" to "مهم", "URGENT" to "فوری").forEach { (code, lbl) ->
                        FilterChip(selected = priority == code, onClick = { priority = code }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ReminderItem(
                            title = title,
                            description = desc,
                            category = category,
                            patientName = patientName,
                            targetDateJalali = targetDate.toLatinDigits(),
                            daysBefore = daysBefore.toLatinDigits().toLongOrNull() ?: 2L,
                            priority = priority
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("ثبت یادآور") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun InventoryScreen(
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val itemsList by viewModel.inventory.collectAsState()
    val sections = listOf("کل انبار", "آلارم کمبود", "ترمیمی و اندو", "ایمپلنت و جراحی", "مصرفی عمومی")
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = AppModule.INVENTORY.palette

    val filtered = remember(itemsList, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        itemsList.filter { item ->
            val matchQ = q.isEmpty() || item.name.lowercase().contains(q) || item.brand.lowercase().contains(q)
            val matchS = when (selectedSection) {
                1 -> item.lowStock
                2 -> item.category.contains("ترمیمی") || item.category.contains("اندو")
                3 -> item.category.contains("ایمپلنت") || item.category.contains("جراحی")
                4 -> item.category.contains("مصرفی") || item.category.contains("عمومی")
                else -> true
            }
            matchQ && matchS
        }
    }

    MinaModuleShell(
        title = AppModule.INVENTORY.titleFa,
        subtitle = "${itemsList.count { it.lowStock }.toPersianDigits()} قلم دارای آلارم کمبود موجودی",
        icon = iconForModule(AppModule.INVENTORY),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = "کالای جدید"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = Icons.Rounded.Inventory2,
                title = "کالایی در انبار ثبت نشده است",
                subtitle = "مواد مصرفی، کامپوزیت، فایل اندو و قطعات ایمپلنت را با آستانه آلارم کمبود ثبت کنید.",
                accentColor = palette.primary,
                actionLabel = "ثبت کالا در انبار",
                onAction = { showAddDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(
                            1.2.dp,
                            if (item.lowStock) Color(0xFFD81B48) else palette.primary.copy(alpha = 0.24f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (item.lowStock) {
                                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFE5EC)) {
                                                Text(
                                                    "کمبود موجودی",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFD81B48),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text("${item.category} • ${item.brand.ifBlank { "عمومی" }} • انقضا: ${item.expiryDateJalali.ifBlank { "—" }.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilledTonalIconButton(onClick = { viewModel.adjustInventory(item, -1L) }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "کاهش")
                                    }
                                    Text(
                                        text = "${item.quantity.toPersianDigits()} ${item.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.lowStock) Color(0xFFD81B48) else palette.primary
                                    )
                                    FilledTonalIconButton(onClick = { viewModel.adjustInventory(item, 1L) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "افزایش")
                                    }
                                }
                            }
                            Text(
                                "حداقل مجاز: ${item.minThreshold.toPersianDigits()} | قیمت واحد: ${item.unitPrice.toTomanString()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MinaInkSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        InventoryEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { item -> viewModel.saveInventory(item) { showAddDialog = false } }
        )
    }
}

@Composable
private fun InventoryEditorDialog(
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ترمیمی و اندو") }
    var brand by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("بسته") }
    var qtyStr by remember { mutableStateOf("10") }
    var minStr by remember { mutableStateOf("3") }
    var priceStr by remember { mutableStateOf("0") }
    var expiry by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("ثبت کالا در انبار مطب", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کالا / ماده مصرفی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("دسته‌بندی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("برند") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("واحد") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text("موجودی فعلی") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("حد آلارم کمبود") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("قیمت واحد") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("تاریخ انقضا") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        InventoryItem(
                            name = name,
                            category = category,
                            brand = brand,
                            unit = unit,
                            quantity = qtyStr.toLatinDigits().toLongOrNull() ?: 0L,
                            minThreshold = minStr.toLatinDigits().toLongOrNull() ?: 3L,
                            unitPrice = priceStr.toLatinDigits().toLongOrNull() ?: 0L,
                            expiryDateJalali = expiry.toLatinDigits()
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("ذخیره در انبار") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun MessagesAndMarketingScreen(
    module: AppModule,
    viewModel: ClinicViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val isMarketing = module == AppModule.MARKETING

    val sections = if (isMarketing) {
        listOf("همه کمپین‌ها", "تخفیف و مناسبت", "باشگاه بیماران", "ارسال‌شده")
    } else {
        listOf("همه پیام‌ها", "پیامک نوبت", "یادآوری قسط و چک", "پیگیری ایمپلنت")
    }
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val palette = module.palette

    val filtered = remember(messages, isMarketing, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        messages.filter { m ->
            val matchMod = if (isMarketing) m.channel == "AD_CAMPAIGN" else m.channel != "AD_CAMPAIGN"
            val matchQ = q.isEmpty() || m.title.lowercase().contains(q) || m.body.lowercase().contains(q) || m.recipientName.lowercase().contains(q)
            val matchS = when {
                selectedSection == 0 -> true
                isMarketing && selectedSection == 3 -> m.status == "SENT"
                !isMarketing && selectedSection == 2 -> m.audienceType == "DEBTORS"
                !isMarketing && selectedSection == 3 -> m.audienceType == "IMPLANT_FOLLOWUP"
                else -> true
            }
            matchMod && matchQ && matchS
        }
    }

    MinaModuleShell(
        title = module.titleFa,
        subtitle = if (isMarketing) "کمپین‌های تبلیغاتی، تبریک و بازگشت بیماران" else "پیامک و واتساپ پیگیری بیماران و نوبت‌ها",
        icon = iconForModule(module),
        palette = palette,
        sections = sections,
        selectedSectionIndex = selectedSection,
        onSelectSection = { selectedSection = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onBack = onBack,
        onAddClick = { showAddDialog = true },
        addLabel = if (isMarketing) "کمپین جدید" else "پیام جدید"
    ) {
        if (filtered.isEmpty()) {
            EmptyModuleState(
                icon = iconForModule(module),
                title = if (isMarketing) "کمپین تبلیغاتی ثبت نشده است" else "پیامی ثبت نشده است",
                subtitle = "قالب پیامک پیگیری، یادآوری نوبت یا کمپین مناسبتی ایجاد کنید و مستقیم از طریق پیامک گوشی ارسال نمایید.",
                accentColor = palette.primary,
                actionLabel = if (isMarketing) "ایجاد کمپین" else "نوشتن پیام",
                onAction = { showAddDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(msg.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(msg.scheduledDateJalali.toPersianDigits(), style = MaterialTheme.typography.labelSmall, color = palette.primary)
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = MinaInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (msg.recipientPhone.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${msg.recipientPhone}")).apply {
                                                putExtra("sms_body", msg.body)
                                            }
                                            context.startActivity(smsIntent)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ارسال پیامک")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.deleteItem("messages", msg.id) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("حذف", color = Color(0xFFD81B48))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MessageEditorDialog(
            isMarketing = isMarketing,
            onDismiss = { showAddDialog = false },
            onSave = { msg -> viewModel.saveMessage(msg) { showAddDialog = false } }
        )
    }
}

@Composable
private fun MessageEditorDialog(
    isMarketing: Boolean,
    onDismiss: () -> Unit,
    onSave: (MessageCampaign) -> Unit
) {
    val today = remember { JalaliCalendar.today().toIsoString() }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(if (isMarketing) "ALL_PATIENTS" else "PATIENT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(if (isMarketing) "ایجاد کمپین تبلیغاتی" else "ثبت پیام پیگیری بیمار", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipientName, onValueChange = { recipientName = it }, label = { Text("نام مخاطب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipientPhone, onValueChange = { recipientPhone = it }, label = { Text("شماره موبایل گیرنده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("متن پیام *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MessageCampaign(
                            title = title,
                            body = body,
                            channel = if (isMarketing) "AD_CAMPAIGN" else "SMS",
                            audienceType = audience,
                            recipientName = recipientName,
                            recipientPhone = recipientPhone.toLatinDigits(),
                            scheduledDateJalali = today,
                            status = "SCHEDULED"
                        )
                    )
                },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
