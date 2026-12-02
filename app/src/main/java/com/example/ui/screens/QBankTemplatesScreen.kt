package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.MinaModuleShell
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.util.MinaHaptics
import com.example.util.toLatinDigits
import com.example.util.toPersianDigits
import com.example.util.toTomanString
import com.example.viewmodel.ClinicViewModel

private val QBankDefaultCategories = listOf(
    "درمان ریشه",
    "ترمیمی و زیبایی",
    "ایمپلنت و جراحی",
    "پروتز ثابت",
    "عمومی و پیشگیری"
)

@Composable
fun QBankTemplatesScreen(
    viewModel: ClinicViewModel,
    onBack: (() -> Unit)? = null,
    onOpenPatients: () -> Unit = {}
) {
    val services by viewModel.services.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val staff by viewModel.staff.collectAsState()
    val activeStaff by viewModel.activeStaff.collectAsState()
    val view = LocalView.current

    val sections = listOf(
        "همه الگوها",
        "درمان ریشه",
        "ترمیمی و زیبایی",
        "ایمپلنت و جراحی",
        "پروتز ثابت",
        "عمومی و پیشگیری",
        "غیرفعال‌ها"
    )
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    // Batch selection basket IDs for fast multi-service billing
    var selectedTemplateIds by remember { mutableStateOf(setOf<String>()) }
    var templatesToApply by remember { mutableStateOf<List<DentalServiceItem>?>(null) }
    var editingTemplate by remember { mutableStateOf<DentalServiceItem?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    val palette = AppModule.QBANK.palette

    val filteredTemplates = remember(services, selectedSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        services.filter { srv ->
            val matchQuery = q.isEmpty() ||
                srv.name.lowercase().contains(q) ||
                srv.category.lowercase().contains(q)
            val matchSection = when (selectedSection) {
                0 -> srv.active
                1 -> srv.active && srv.category.contains("ریشه")
                2 -> srv.active && (srv.category.contains("ترمیمی") || srv.category.contains("زیبایی"))
                3 -> srv.active && (srv.category.contains("ایمپلنت") || srv.category.contains("جراحی"))
                4 -> srv.active && srv.category.contains("پروتز")
                5 -> srv.active && (srv.category.contains("عمومی") || srv.category.contains("جرم") || srv.category.contains("پیشگیری"))
                6 -> !srv.active
                else -> true
            }
            matchQuery && matchSection
        }
    }

    val basketTemplates = remember(services, selectedTemplateIds) {
        services.filter { it.id in selectedTemplateIds }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MinaModuleShell(
            title = AppModule.QBANK.titleFa,
            subtitle = "${services.count { it.active }.toPersianDigits()} الگوی ثابت آماده ثبت سریع",
            icon = iconForModule(AppModule.QBANK),
            palette = palette,
            sections = sections,
            selectedSectionIndex = selectedSection,
            onSelectSection = { selectedSection = it },
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            onBack = onBack,
            onAddClick = {
                editingTemplate = null
                showTemplateDialog = true
            },
            addLabel = "الگوی جدید"
        ) {
            if (filteredTemplates.isEmpty()) {
                EmptyModuleState(
                    icon = Icons.Rounded.Widgets,
                    title = "الگویی در این دسته یافت نشد",
                    subtitle = "الگوهای ثابت درمان مثل عصب‌کشی یا جرم‌گیری را تعریف کنید تا با یک لمس به پرونده بیمار اضافه شوند.",
                    accentColor = palette.primary,
                    actionLabel = "تعریف الگوی ثابت",
                    onAction = {
                        editingTemplate = null
                        showTemplateDialog = true
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 6.dp,
                        bottom = if (basketTemplates.isNotEmpty()) 178.dp else 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTemplates, key = { it.id }) { srv ->
                        val isInBasket = srv.id in selectedTemplateIds
                        QBankTemplateCard(
                            service = srv,
                            selected = isInBasket,
                            accentColor = palette.primary,
                            softTint = palette.softTint,
                            canManage = activeStaff.canEditPrices || activeStaff.role == "MANAGER",
                            canDelete = activeStaff.canDeleteRecords || activeStaff.role == "MANAGER",
                            onToggleSelect = {
                                MinaHaptics.selectionTick(view)
                                selectedTemplateIds = if (isInBasket) {
                                    selectedTemplateIds - srv.id
                                } else {
                                    selectedTemplateIds + srv.id
                                }
                            },
                            onQuickApply = {
                                MinaHaptics.tapKey(view)
                                templatesToApply = listOf(srv)
                            },
                            onEdit = {
                                editingTemplate = srv
                                showTemplateDialog = true
                            },
                            onDelete = {
                                MinaHaptics.rejectOrAlert(view)
                                viewModel.deleteItem("services", srv.id)
                            }
                        )
                    }
                }
            }
        }

        // Floating Quick-Apply Basket above bottom dock
        AnimatedVisibility(
            visible = basketTemplates.isNotEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
        ) {
            val totalSum = basketTemplates.sumOf { it.defaultPrice }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.primary,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${basketTemplates.size.toPersianDigits()} خدمت انتخاب‌شده",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "جمع تعرفه: ${totalSum.toTomanString()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { selectedTemplateIds = emptySet() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن سبد", tint = Color.White)
                        }
                        Button(
                            onClick = {
                                MinaHaptics.tapKey(view)
                                templatesToApply = basketTemplates
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = palette.primary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("qbank_batch_apply_button")
                        ) {
                            Text("ثبت در پرونده", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showTemplateDialog) {
        QBankTemplateEditorDialog(
            existing = editingTemplate,
            accentColor = palette.primary,
            onDismiss = { showTemplateDialog = false },
            onSave = { item ->
                viewModel.saveServiceItem(item) { showTemplateDialog = false }
            }
        )
    }

    templatesToApply?.let { list ->
        QBankApplyToPatientDialog(
            templates = list,
            patients = patients,
            doctors = staff.filter { it.role == "MANAGER" || it.role == "DOCTOR" }
                .map { it.fullName }
                .ifEmpty { listOf("دکتر مهدی امیری") },
            accentColor = palette.primary,
            onDismiss = { templatesToApply = null },
            onGoToPatients = {
                templatesToApply = null
                onOpenPatients()
            },
            onConfirm = { patient, manualName, doctor, quadrant, tooth, discount, overrideTotal, createFin, payType, paidNow, notes ->
                viewModel.applyQBankTemplatesToPatient(
                    templates = list,
                    patient = patient,
                    manualPatientName = manualName,
                    doctorName = doctor,
                    quadrant = quadrant,
                    toothNumber = tooth,
                    discountAmount = discount,
                    manualTotalOverride = overrideTotal,
                    createFinancialEntry = createFin,
                    paymentType = payType,
                    paidNowAmount = paidNow,
                    notes = notes
                ) {
                    MinaHaptics.confirmSuccess(view)
                    templatesToApply = null
                    selectedTemplateIds = emptySet()
                }
            }
        )
    }
}

@Composable
private fun QBankTemplateCard(
    service: DentalServiceItem,
    selected: Boolean,
    accentColor: Color,
    softTint: Color,
    canManage: Boolean,
    canDelete: Boolean,
    onToggleSelect: () -> Unit,
    onQuickApply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 10.dp,
            bottomStart = 24.dp,
            bottomEnd = 24.dp
        ),
        color = if (selected) softTint else Color.White.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accentColor else accentColor.copy(alpha = 0.22f)
        ),
        shadowElevation = if (selected) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qbank_card_${service.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = softTint) {
                        Text(
                            text = service.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${service.defaultDurationMinutes.toPersianDigits()} دقیقه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MinaInkSecondary
                    )
                    if (!service.active) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFEBEE)) {
                            Text(
                                text = "غیرفعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC62828),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Multi-select toggle badge
                Surface(
                    onClick = onToggleSelect,
                    shape = CircleShape,
                    color = if (selected) accentColor else Color(0xFFF1F4FA),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = "انتخاب گروهی",
                            tint = if (selected) Color.White else accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = service.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MinaInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = service.defaultPrice.toTomanString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    if (service.defaultLabCost > 0L) {
                        Text(
                            text = "لابراتوار: ${service.defaultLabCost.toTomanString()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MinaInkSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onQuickApply,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("qbank_apply_${service.id}")
                ) {
                    Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن به پرونده بیمار", style = MaterialTheme.typography.labelLarge)
                }

                if (canManage) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش الگو", tint = accentColor)
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الگو", tint = Color(0xFFD81B48))
                    }
                }
            }
        }
    }
}

@Composable
private fun QBankTemplateEditorDialog(
    existing: DentalServiceItem?,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (DentalServiceItem) -> Unit
) {
    var category by remember { mutableStateOf(existing?.category ?: QBankDefaultCategories.first()) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var priceStr by remember { mutableStateOf((existing?.defaultPrice ?: 0L).takeIf { it > 0L }?.toString() ?: "") }
    var labCostStr by remember { mutableStateOf((existing?.defaultLabCost ?: 0L).toString()) }
    var durationStr by remember { mutableStateOf((existing?.defaultDurationMinutes ?: 30L).toString()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (existing == null) "تعریف الگوی ثابت درمان" else "ویرایش الگوی درمان",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("دسته‌بندی درمان:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QBankDefaultCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("نام دسته‌بندی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("عنوان الگوی درمان * (مثلاً عصب‌کشی مولر)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qbank_template_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("تعرفه ثابت (تومان) *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qbank_template_price_input")
                    )
                    OutlinedTextField(
                        value = labCostStr,
                        onValueChange = { labCostStr = it },
                        label = { Text("لابراتوار (تومان)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it },
                    label = { Text("مدت استاندارد (دقیقه)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الگو در کیوبانک فعال باشد", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            val price = priceStr.toLatinDigits().toLongOrNull() ?: 0L
            Button(
                onClick = {
                    onSave(
                        (existing ?: DentalServiceItem()).copy(
                            category = category.trim().ifBlank { "عمومی و پیشگیری" },
                            name = name.trim(),
                            defaultPrice = price,
                            defaultLabCost = labCostStr.toLatinDigits().toLongOrNull() ?: 0L,
                            defaultDurationMinutes = (durationStr.toLatinDigits().toLongOrNull() ?: 30L).coerceIn(5L, 480L),
                            active = active
                        )
                    )
                },
                enabled = name.isNotBlank() && category.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("qbank_save_template_button")
            ) {
                Text("ذخیره الگو")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun QBankApplyToPatientDialog(
    templates: List<DentalServiceItem>,
    patients: List<Patient>,
    doctors: List<String>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onGoToPatients: () -> Unit,
    onConfirm: (
        patient: Patient?,
        manualPatientName: String,
        doctorName: String,
        quadrant: String,
        toothNumber: Long,
        discountAmount: Long,
        manualTotalOverride: Long?,
        createFinancialEntry: Boolean,
        paymentType: String,
        paidNowAmount: Long,
        notes: String
    ) -> Unit
) {
    val view = LocalView.current
    var patientFilter by remember { mutableStateOf("") }
    var selectedPatient by remember { mutableStateOf(patients.firstOrNull()) }
    var manualPatientName by remember { mutableStateOf(selectedPatient?.fullName ?: "") }
    var doctorName by remember { mutableStateOf(selectedPatient?.assignedDoctorName?.ifBlank { doctors.first() } ?: doctors.first()) }
    var quadrant by remember { mutableStateOf("UR") }
    var toothNum by remember { mutableIntStateOf(6) }

    val defaultSum = remember(templates) { templates.sumOf { it.defaultPrice } }
    var singlePriceOverrideStr by remember { mutableStateOf(defaultSum.toString()) }
    var discountStr by remember { mutableStateOf("0") }
    var createFinancial by remember { mutableStateOf(true) }
    var selectedPayType by remember { mutableStateOf("CASH") }
    var paidNowStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    val effectiveBase = if (templates.size == 1) {
        singlePriceOverrideStr.toLatinDigits().toLongOrNull() ?: defaultSum
    } else {
        defaultSum
    }
    val discount = discountStr.toLatinDigits().toLongOrNull()?.coerceIn(0L, effectiveBase) ?: 0L
    val finalTotal = (effectiveBase - discount).coerceAtLeast(0L)
    val paidNow = paidNowStr.toLatinDigits().toLongOrNull()?.coerceIn(0L, finalTotal) ?: 0L

    val matchingPatients = remember(patients, patientFilter) {
        val q = patientFilter.trim().lowercase()
        if (q.isEmpty()) patients else patients.filter {
            it.fullName.lowercase().contains(q) || it.fileNumber.lowercase().contains(q) || it.phone.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column {
                Text("ثبت سریع از کیوبانک در پرونده", fontWeight = FontWeight.Bold)
                Text(
                    text = templates.joinToString(" + ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (patients.isNotEmpty()) {
                    OutlinedTextField(
                        value = patientFilter,
                        onValueChange = { patientFilter = it },
                        label = { Text("جستجوی سریع بیمار (نام / شماره پرونده / موبایل)") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingPatients.take(8).forEach { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = {
                                    MinaHaptics.selectionTick(view)
                                    selectedPatient = p
                                    manualPatientName = p.fullName
                                    if (p.assignedDoctorName.isNotBlank()) doctorName = p.assignedDoctorName
                                },
                                label = { Text("${p.fullName} (${p.fileNumber.toPersianDigits()})") }
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onGoToPatients,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF4E5)
                    ) {
                        Text(
                            text = "هنوز پرونده بیماری ثبت نشده؛ می‌توانید نام بیمار را دستی وارد کنید یا به بخش بیماران بروید.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = manualPatientName,
                    onValueChange = {
                        manualPatientName = it
                        if (selectedPatient?.fullName != it) selectedPatient = null
                    },
                    label = { Text("نام بیمار *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    doctors.forEach { doc ->
                        FilterChip(
                            selected = doctorName == doc,
                            onClick = { doctorName = doc },
                            label = { Text(doc, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "موقعیت پالمر: ${DentalLabels.palmerDisplay(quadrant, toothNum.toLong())}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                                .background(if (toothNum == n) accentColor else Color(0xFFEDF0F7))
                                .clickable {
                                    MinaHaptics.selectionTick(view)
                                    toothNum = n
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n.toPersianDigits(), color = if (toothNum == n) Color.White else MinaInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (templates.size == 1) {
                        OutlinedTextField(
                            value = singlePriceOverrideStr,
                            onValueChange = { singlePriceOverrideStr = it },
                            label = { Text("تعرفه (تومان)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text("تخفیف (تومان)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentColor.copy(alpha = 0.09f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("جمع هزینه قابل افزودن به پرونده:", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = finalTotal.toTomanString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ثبت همزمان بدهی/تراکنش در بخش مالی", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = createFinancial, onCheckedChange = { createFinancial = it })
                }

                if (createFinancial) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CASH" to "نقدی", "CARD" to "کارتخوان", "INSTALLMENT" to "قسطی", "CHEQUE" to "چک").forEach { (code, lbl) ->
                            FilterChip(
                                selected = selectedPayType == code,
                                onClick = { selectedPayType = code },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = paidNowStr,
                        onValueChange = { paidNowStr = it },
                        label = { Text("مبلغ پرداختی فعلی (تومان)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت کلینیکی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        selectedPatient,
                        manualPatientName,
                        doctorName,
                        quadrant,
                        toothNum.toLong(),
                        discount,
                        if (templates.size == 1) singlePriceOverrideStr.toLatinDigits().toLongOrNull() else null,
                        createFinancial,
                        selectedPayType,
                        paidNow,
                        notes
                    )
                },
                enabled = manualPatientName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("qbank_confirm_apply_button")
            ) {
                Text("ثبت در پرونده بیمار")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
