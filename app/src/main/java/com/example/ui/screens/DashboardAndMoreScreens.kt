package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.*
import com.example.ui.components.AnimatedNotificationBell
import com.example.ui.components.GeminiFluidBackground
import com.example.ui.components.QBankModuleTile
import com.example.ui.theme.MinaInk
import com.example.ui.theme.MinaInkSecondary
import com.example.ui.theme.ModulePalettes
import com.example.util.JalaliCalendar
import com.example.util.MinaHaptics
import com.example.util.toPersianDigits
import com.example.util.toTomanString
import com.example.viewmodel.ClinicViewModel

fun iconForModule(module: AppModule): ImageVector = when (module) {
    AppModule.DASHBOARD -> Icons.Rounded.SpaceDashboard
    AppModule.APPOINTMENTS -> Icons.Rounded.EventAvailable
    AppModule.PATIENTS -> Icons.Rounded.PeopleAlt
    AppModule.TREATMENTS -> Icons.Rounded.MedicalServices
    AppModule.QBANK -> Icons.Rounded.Widgets
    AppModule.LAB -> Icons.Rounded.Biotech
    AppModule.IMPLANTS -> Icons.Rounded.Hardware
    AppModule.FINANCIALS -> Icons.Rounded.AccountBalanceWallet
    AppModule.CALENDAR -> Icons.Rounded.CalendarMonth
    AppModule.REMINDERS -> Icons.Rounded.AlarmOn
    AppModule.INVENTORY -> Icons.Rounded.Inventory2
    AppModule.MESSAGES -> Icons.Rounded.Forum
    AppModule.MARKETING -> Icons.Rounded.Campaign
    AppModule.AI_ASSISTANT -> Icons.Rounded.AutoAwesome
    AppModule.SETTINGS -> Icons.Rounded.Tune
    AppModule.MORE -> Icons.Rounded.GridView
}

@Composable
fun DashboardScreen(
    viewModel: ClinicViewModel,
    onOpenModule: (AppModule) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccountSheet: () -> Unit,
    onQuickCallAppointment: (phone: String, existingPatient: Patient?) -> Unit
) {
    val patients by viewModel.patients.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val treatments by viewModel.treatments.collectAsState()
    val labOrders by viewModel.labOrders.collectAsState()
    val implants by viewModel.implants.collectAsState()
    val financials by viewModel.financials.collectAsState()
    val inventory by viewModel.inventory.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val services by viewModel.services.collectAsState()
    val alerts by viewModel.smartAlerts.collectAsState()

    val todayIso = remember { JalaliCalendar.today().toIsoString() }
    val todayAppointments = remember(appointments, todayIso) {
        appointments.count { it.jalaliDate == todayIso && it.status != "CANCELLED" }
    }
    val activeLabs = remember(labOrders) { labOrders.count { it.stage != "DELIVERED" } }
    val activeImplants = remember(implants) { implants.count { it.stage != "DELIVERED" } }
    val pendingCheques = remember(financials) {
        financials.count { it.status != "PAID" && (it.paymentType == "CHEQUE" || it.paymentType == "INSTALLMENT" || it.paymentType == "GUARANTEE_CHEQUE") }
    }
    val totalPendingAmount = remember(financials) { financials.sumOf { it.remainingAmount } }
    val lowStockCount = remember(inventory) { inventory.count { it.lowStock } }

    var showCallerDialog by remember { mutableStateOf(false) }

    val dashboardTiles = listOf(
        AppModule.APPOINTMENTS to todayAppointments,
        AppModule.PATIENTS to patients.size,
        AppModule.QBANK to services.count { it.active },
        AppModule.TREATMENTS to treatments.size,
        AppModule.LAB to activeLabs,
        AppModule.IMPLANTS to activeImplants,
        AppModule.FINANCIALS to pendingCheques,
        AppModule.REMINDERS to reminders.count { !it.completed },
        AppModule.AI_ASSISTANT to null,
        AppModule.CALENDAR to null
    )

    GeminiFluidBackground(palette = ModulePalettes.Dashboard) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            // Top Bar: MinaDental Logo + Brand | User Avatar Icon (no secretary clutter!) + Swinging Colorful Bell
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_minadental_logo),
                            contentDescription = "لوگوی مینادنتال",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(6.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column {
                            Text(
                                text = "مینادنتال",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MinaInk
                            )
                            Text(
                                text = JalaliCalendar.todayFullLabel(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MinaInkSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Single sleek User Avatar Icon button (shows logged-in user, staff switch, add user, sign out)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_user_avatar_button")
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF7C4DFF), Color(0xFF536DFE))
                                    )
                                )
                                .clickable(onClick = onOpenAccountSheet),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "حساب کاربری و پرسنل",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        AnimatedNotificationBell(
                            alertCount = alerts.size,
                            onClick = onOpenNotifications
                        )
                    }
                }
            }

            // Reimagined Colorful Compact Clinical Command Center (replaces dark bank card!)
            item {
                ClinicalCommandDeck(
                    todayAppointments = todayAppointments,
                    activeLabs = activeLabs,
                    activeImplants = activeImplants,
                    pendingCheques = pendingCheques,
                    totalPendingAmount = totalPendingAmount,
                    lowStockCount = lowStockCount,
                    onOpenModule = onOpenModule,
                    onOpenCallerLookup = { showCallerDialog = true }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ماژول‌های اصلی مطب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MinaInk
                    )
                    TextButton(onClick = { onOpenModule(AppModule.MORE) }) {
                        Text(
                            text = "مشاهده همه (${15.toPersianDigits()})",
                            color = ModulePalettes.Dashboard.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Edge-to-edge 2-column QBank Curved-Corner Tiles
            val rows = dashboardTiles.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (mod, count) ->
                        QBankModuleTile(
                            title = mod.titleFa,
                            subtitle = mod.subtitleFa,
                            icon = iconForModule(mod),
                            palette = mod.palette,
                            badgeCount = count,
                            tag = "tile_${mod.name.lowercase()}",
                            onClick = { onOpenModule(mod) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showCallerDialog) {
        IncomingCallLookupDialog(
            viewModel = viewModel,
            onDismiss = { showCallerDialog = false },
            onBookAppointment = { phone, patient ->
                showCallerDialog = false
                onQuickCallAppointment(phone, patient)
            }
        )
    }
}

@Composable
private fun ClinicalCommandDeck(
    todayAppointments: Int,
    activeLabs: Int,
    activeImplants: Int,
    pendingCheques: Int,
    totalPendingAmount: Long,
    lowStockCount: Int,
    onOpenModule: (AppModule) -> Unit,
    onOpenCallerLookup: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 8.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF6B4EFF),
                            Color(0xFF9C4DFF),
                            Color(0xFFE94B8B),
                            Color(0xFF1CB5E0)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "نبض زنده مطب مینادنتال",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "مانده دریافتی پرونده‌ها: ${totalPendingAmount.toTomanString()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                    Surface(
                        onClick = onOpenCallerLookup,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("caller_lookup_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneInTalk,
                                contentDescription = "استعلام تماس بیمار",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "تماس بیمار",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Multi-color compact KPI pills strip for instant clinical access
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        HeroMetricPill(
                            label = "نوبت امروز",
                            value = todayAppointments.toPersianDigits(),
                            tint = Color(0xFF00D2FF),
                            icon = Icons.Rounded.EventAvailable,
                            onClick = { onOpenModule(AppModule.APPOINTMENTS) }
                        )
                    }
                    item {
                        HeroMetricPill(
                            label = "چک و قسط",
                            value = pendingCheques.toPersianDigits(),
                            tint = Color(0xFFFFCA28),
                            icon = Icons.Rounded.ReceiptLong,
                            onClick = { onOpenModule(AppModule.FINANCIALS) }
                        )
                    }
                    item {
                        HeroMetricPill(
                            label = "لابراتوار",
                            value = activeLabs.toPersianDigits(),
                            tint = Color(0xFFFF8A50),
                            icon = Icons.Rounded.Biotech,
                            onClick = { onOpenModule(AppModule.LAB) }
                        )
                    }
                    item {
                        HeroMetricPill(
                            label = "ایمپلنت",
                            value = activeImplants.toPersianDigits(),
                            tint = Color(0xFF8C9EFF),
                            icon = Icons.Rounded.Hardware,
                            onClick = { onOpenModule(AppModule.IMPLANTS) }
                        )
                    }
                    item {
                        HeroMetricPill(
                            label = "کمبود انبار",
                            value = lowStockCount.toPersianDigits(),
                            tint = Color(0xFFA5D6A7),
                            icon = Icons.Rounded.Inventory2,
                            onClick = { onOpenModule(AppModule.INVENTORY) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    tint: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF1A1B2E), modifier = Modifier.size(16.dp))
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
            }
        }
    }
}

@Composable
fun IncomingCallLookupDialog(
    viewModel: ClinicViewModel,
    onDismiss: () -> Unit,
    onBookAppointment: (String, Patient?) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    val matchedPatient = remember(phone) { viewModel.findPatientByPhone(phone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PhoneCallback, contentDescription = null, tint = ModulePalettes.Appointments.primary)
                Text("تشخیص هوشمند تماس بیمار", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره تماس بیمار را وارد کنید") },
                    placeholder = { Text("0912...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (phone.length >= 4) {
                    if (matchedPatient != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFE5FBF3),
                            border = BorderStroke(1.dp, Color(0xFF00A878))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "پرونده یافت شد: ${matchedPatient.fullName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006B4B)
                                )
                                Text(
                                    text = "شماره پرونده: ${matchedPatient.fileNumber} • پزشک: ${matchedPatient.assignedDoctorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MinaInk
                                )
                                Text(
                                    text = "مرحله فعلی: ${DentalLabels.labelFor(DentalLabels.patientStages, matchedPatient.activeStage)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF00A878)
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFF4E5),
                            border = BorderStroke(1.dp, Color(0xFFFF9800))
                        ) {
                            Text(
                                text = "پرونده‌ای با این شماره ثبت نشده است. می‌توانید فوراً نوبت پذیرش بیمار جدید باز کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MinaInk,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onBookAppointment(phone, matchedPatient) },
                enabled = phone.length >= 4,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (matchedPatient != null) "ثبت نوبت برای بیمار" else "تعیین نوبت بیمار جدید")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

/**
 * More Modules Screen ("بیشتر"):
 * Edge-to-edge 2-column grid of ALL 14 MinaDental modules in curved-corner QBank tiles with unique colors.
 */
@Composable
fun MoreModulesScreen(
    viewModel: ClinicViewModel,
    onOpenModule: (AppModule) -> Unit
) {
    val patients by viewModel.patients.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val treatments by viewModel.treatments.collectAsState()
    val labOrders by viewModel.labOrders.collectAsState()
    val implants by viewModel.implants.collectAsState()
    val financials by viewModel.financials.collectAsState()
    val inventory by viewModel.inventory.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val services by viewModel.services.collectAsState()

    val allModules = listOf(
        AppModule.APPOINTMENTS to appointments.size,
        AppModule.PATIENTS to patients.size,
        AppModule.QBANK to services.count { it.active },
        AppModule.TREATMENTS to treatments.size,
        AppModule.LAB to labOrders.size,
        AppModule.IMPLANTS to implants.size,
        AppModule.FINANCIALS to financials.size,
        AppModule.CALENDAR to null,
        AppModule.REMINDERS to reminders.count { !it.completed },
        AppModule.INVENTORY to inventory.count { it.lowStock }.takeIf { it > 0 },
        AppModule.MESSAGES to messages.count { it.channel != "AD_CAMPAIGN" },
        AppModule.MARKETING to messages.count { it.channel == "AD_CAMPAIGN" },
        AppModule.AI_ASSISTANT to null,
        AppModule.SETTINGS to null
    )

    GeminiFluidBackground(palette = ModulePalettes.More) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "همه بخش‌های مینادنتال",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MinaInk
                    )
                    Text(
                        text = "دسترسی یکپارچه به کلیه ماژول‌های کلینیکی و مدیریتی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MinaInkSecondary
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allModules) { (mod, count) ->
                    QBankModuleTile(
                        title = mod.titleFa,
                        subtitle = mod.subtitleFa,
                        icon = iconForModule(mod),
                        palette = mod.palette,
                        badgeCount = count,
                        tag = "more_tile_${mod.name.lowercase()}",
                        onClick = { onOpenModule(mod) }
                    )
                }
            }
        }
    }
}

/**
 * Tactile Keyboard-Key QBank Floating Bottom Dock with safe NavigationBar insets.
 */
@Composable
fun QBankBottomDock(
    selectedTab: DockTab,
    onSelectTab: (DockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(28.dp), spotColor = Color(0xFF4A3AFF).copy(alpha = 0.25f)),
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White, Color(0xFFDCDFF5))
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    LaunchedEffect(pressed) {
                        if (pressed) MinaHaptics.selectionTick(view)
                    }
                    val keyOffset by animateFloatAsState(
                        targetValue = if (pressed) 6f else if (selected) -3f else 0f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 540f),
                        label = "dock_key_${tab.name}"
                    )
                    val keyScale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
                        label = "dock_scale_${tab.name}"
                    )
                    val palette = tab.module.palette
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .graphicsLayer {
                                translationY = keyOffset
                                scaleX = keyScale
                                scaleY = keyScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) palette.softTint else Color.Transparent
                            )
                            .testTag("dock_tab_${tab.name.lowercase()}")
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    MinaHaptics.tapKey(view)
                                    onSelectTab(tab)
                                }
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = iconForModule(tab.module),
                            contentDescription = tab.labelFa,
                            tint = if (selected) palette.primary else MinaInkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.primary else MinaInkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * World-class Side-Sliding Notification Panel (کشویی از کنار).
 */
@Composable
fun NotificationSideDrawer(
    visible: Boolean,
    alerts: List<SmartAlert>,
    onDismiss: () -> Unit,
    onSelectAlert: (AppModule) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(onClick = onDismiss)
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it })
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .align(Alignment.CenterEnd)
                    .shadow(20.dp),
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                color = Color(0xFFFDFDFF)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFFFF6B9D), Color(0xFFFF9A3D)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("مرکز اعلان‌های هوشمند", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${alerts.size.toPersianDigits()} هشدار فعال", style = MaterialTheme.typography.bodySmall, color = MinaInkSecondary)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن اعلان‌ها")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    if (alerts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "همه امور مطب مرتب است! اعلان فوری وجود ندارد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MinaInkSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(alerts, key = { it.id }) { alert ->
                                val palette = alert.module.palette
                                Surface(
                                    onClick = {
                                        onDismiss()
                                        onSelectAlert(alert.module)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (alert.urgent) Color(0xFFFFF0F3) else palette.softTint,
                                    border = BorderStroke(
                                        1.dp,
                                        if (alert.urgent) Color(0xFFD81B48).copy(alpha = 0.45f) else palette.primary.copy(alpha = 0.25f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (alert.urgent) Color(0xFFD81B48) else palette.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = iconForModule(alert.module),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = alert.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MinaInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = alert.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MinaInkSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (alert.jalaliDate.isNotBlank()) {
                                                Text(
                                                    text = "تاریخ: ${alert.jalaliDate.toPersianDigits()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * User Account & Active Clinic Staff Switcher Modal Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAccountSheet(
    userEmail: String,
    activeStaff: StaffMember,
    staffList: List<StaffMember>,
    onSwitchStaff: (String) -> Unit,
    onOpenStaffSettings: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(ModulePalettes.Dashboard.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeStaff.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${DentalLabels.labelFor(DentalLabels.staffRoles, activeStaff.role)} • $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MinaInkSecondary
                    )
                }
            }

            HorizontalDivider()

            Text("تعویض کاربر فعال مطب", style = MaterialTheme.typography.labelLarge, color = MinaInkSecondary)
            staffList.forEach { member ->
                val isCurrent = member.id == activeStaff.id
                Surface(
                    onClick = {
                        onSwitchStaff(member.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) ModulePalettes.Dashboard.softTint else Color(0xFFF6F7FB),
                    border = if (isCurrent) BorderStroke(1.2.dp, ModulePalettes.Dashboard.primary) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(member.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${DentalLabels.labelFor(DentalLabels.staffRoles, member.role)} • ${member.phone.toPersianDigits()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MinaInkSecondary
                            )
                        }
                        if (isCurrent) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "فعال", tint = ModulePalettes.Dashboard.primary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenStaffSettings()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن کاربر جدید")
                }

                Button(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD81B48)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("خروج از حساب")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
