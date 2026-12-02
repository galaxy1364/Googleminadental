package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupManager
import com.example.data.ClinicRepository
import com.example.model.*
import com.example.util.JalaliCalendar
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject

class ClinicViewModel(
    private val repository: ClinicRepository,
    private val userEmail: String?
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureClinicInitialized(userEmail)
        }
    }

    private fun <T> Flow<T>.safeStateIn(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            _errorBanner.value = root.localizedMessage ?: "خطا در همگام‌سازی ابری"
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val profile: StateFlow<ClinicProfile?> = repository.observeProfile().safeStateIn(null)
    val patients: StateFlow<List<Patient>> = repository.observePatients().safeStateIn(emptyList())
    val appointments: StateFlow<List<Appointment>> = repository.observeAppointments().safeStateIn(emptyList())
    val treatments: StateFlow<List<TreatmentRecord>> = repository.observeTreatments().safeStateIn(emptyList())
    val labOrders: StateFlow<List<LabOrder>> = repository.observeLabOrders().safeStateIn(emptyList())
    val implants: StateFlow<List<ImplantCase>> = repository.observeImplants().safeStateIn(emptyList())
    val financials: StateFlow<List<FinancialRecord>> = repository.observeFinancials().safeStateIn(emptyList())
    val inventory: StateFlow<List<InventoryItem>> = repository.observeInventory().safeStateIn(emptyList())
    val reminders: StateFlow<List<ReminderItem>> = repository.observeReminders().safeStateIn(emptyList())
    val messages: StateFlow<List<MessageCampaign>> = repository.observeMessages().safeStateIn(emptyList())
    val staff: StateFlow<List<StaffMember>> = repository.observeStaff().safeStateIn(emptyList())
    val services: StateFlow<List<DentalServiceItem>> = repository.observeServices().safeStateIn(emptyList())
    val labsDirectory: StateFlow<List<DentalLabDirectory>> = repository.observeLabsDirectory().safeStateIn(emptyList())

    val activeStaff: StateFlow<StaffMember> = combine(profile, staff) { prof, members ->
        val selected = members.firstOrNull { it.id == prof?.activeStaffId }
            ?: members.firstOrNull { it.role == "MANAGER" }
            ?: members.firstOrNull()
        selected ?: StaffMember(
            id = "manager_mehdi",
            fullName = prof?.managerName ?: "دکتر مهدی امیری",
            role = "MANAGER",
            email = prof?.managerEmail ?: (userEmail ?: ""),
            phone = "09120000000",
            pinCode = "1364",
            compensationModel = "PERCENTAGE",
            commissionPercent = 100L,
            canEditPrices = true,
            canDeleteRecords = true,
            canViewFinancials = true,
            canManageStaff = true,
            active = true
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        StaffMember(
            id = "manager_mehdi",
            fullName = "دکتر مهدی امیری",
            role = "MANAGER",
            canEditPrices = true,
            canDeleteRecords = true,
            canViewFinancials = true,
            canManageStaff = true
        )
    )

    /**
     * Live calculation of every doctor's revenue share across all 3 models:
     * 1) HALF_AFTER_LAB: (Gross - LabCost) / 2
     * 2) FIXED_PER_TREATMENT: fixedFeeAmount * treatmentCount
     * 3) PERCENTAGE: (Gross - LabCost) * commissionPercent / 100
     * Manager (Dr. Mehdi Amiri) receives 100% of personal production + clinic residual from partner doctors.
     */
    val doctorShares: StateFlow<List<DoctorShareSummary>> =
        combine(treatments, staff) { trList, staffList ->
            val doctorStaff = staffList.filter { it.role == "MANAGER" || it.role == "DOCTOR" }
            val byDoctorName = trList.groupBy { it.doctorName.ifBlank { "دکتر مهدی امیری" } }
            val allNames = (doctorStaff.map { it.fullName } + byDoctorName.keys).distinct()
            allNames.map { name ->
                val member = doctorStaff.firstOrNull { it.fullName == name }
                val docsTr = byDoctorName[name].orEmpty()
                val gross = docsTr.sumOf { it.finalPrice }
                val lab = docsTr.sumOf { it.labCost }
                val netAfterLab = (gross - lab).coerceAtLeast(0L)
                val role = member?.role ?: if (name.contains("امیری")) "MANAGER" else "DOCTOR"
                val model = member?.compensationModel ?: if (role == "MANAGER") "PERCENTAGE" else "HALF_AFTER_LAB"
                val pct = member?.commissionPercent ?: if (role == "MANAGER") 100L else 50L
                val fixed = member?.fixedFeeAmount ?: 0L

                val share = when {
                    role == "MANAGER" && model == "PERCENTAGE" && pct >= 100L -> netAfterLab
                    model == "HALF_AFTER_LAB" -> netAfterLab / 2L
                    model == "FIXED_PER_TREATMENT" -> (fixed * docsTr.size).coerceAtMost(gross)
                    else -> (netAfterLab * pct) / 100L
                }
                DoctorShareSummary(
                    doctorName = name,
                    role = role,
                    compensationModel = model,
                    commissionPercent = pct,
                    fixedFeeAmount = fixed,
                    treatmentCount = docsTr.size,
                    grossProduction = gross,
                    totalLabCost = lab,
                    doctorShare = share,
                    clinicShare = (netAfterLab - share).coerceAtLeast(0L)
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /**
     * Real-time smart notifications panel aggregator:
     * Cheques due/overdue, low-stock inventory, pending lab deliveries, active implant follow-ups,
     * active reminders, and today's appointments.
     */
    val smartAlerts: StateFlow<List<SmartAlert>> = combine(
        appointments,
        financials,
        labOrders,
        implants,
        inventory,
        reminders
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val appts = arr[0] as List<Appointment>
        @Suppress("UNCHECKED_CAST")
        val fins = arr[1] as List<FinancialRecord>
        @Suppress("UNCHECKED_CAST")
        val labs = arr[2] as List<LabOrder>
        @Suppress("UNCHECKED_CAST")
        val imps = arr[3] as List<ImplantCase>
        @Suppress("UNCHECKED_CAST")
        val invs = arr[4] as List<InventoryItem>
        @Suppress("UNCHECKED_CAST")
        val rems = arr[5] as List<ReminderItem>

        val todayStr = JalaliCalendar.today().toIsoString()
        val alerts = mutableListOf<SmartAlert>()

        fins.filter { it.status == "OVERDUE" || it.status == "RETURNED" || (it.paymentType.contains("CHEQUE") && it.status != "PAID") }
            .forEach { f ->
                alerts += SmartAlert(
                    id = "fin_${f.id}",
                    title = "سررسید ${DentalLabels.labelFor(DentalLabels.paymentTypes, f.paymentType)} — ${f.patientName}",
                    subtitle = "مبلغ مانده: ${f.remainingAmount} تومان | یادآوری ${f.reminderDaysBefore} روز قبل",
                    module = AppModule.FINANCIALS,
                    jalaliDate = f.dueDateJalali,
                    urgent = f.status == "OVERDUE" || f.status == "RETURNED"
                )
            }

        invs.filter { it.lowStock }.forEach { item ->
            alerts += SmartAlert(
                id = "inv_${item.id}",
                title = "آلارم کمبود انبار: ${item.name}",
                subtitle = "موجودی فعلی ${item.quantity} ${item.unit} (حداقل مجاز ${item.minThreshold})",
                module = AppModule.INVENTORY,
                jalaliDate = todayStr,
                urgent = true
            )
        }

        labs.filter { it.stage != "DELIVERED" }.forEach { l ->
            alerts += SmartAlert(
                id = "lab_${l.id}",
                title = "لابراتوار ${l.labName} — ${l.patientName}",
                subtitle = "${l.prosthesisType} (${l.palmerTooth}) • مرحله: ${DentalLabels.labelFor(DentalLabels.labStages, l.stage)}",
                module = AppModule.LAB,
                jalaliDate = l.dueDateJalali,
                urgent = l.dueDateJalali <= todayStr
            )
        }

        imps.filter { it.stage != "DELIVERED" }.forEach { imp ->
            alerts += SmartAlert(
                id = "imp_${imp.id}",
                title = "پیگیری ایمپلنت ${imp.patientName} (${imp.palmerTooth})",
                subtitle = "برند ${imp.brandSystem} • مرحله: ${DentalLabels.labelFor(DentalLabels.implantStages, imp.stage)}",
                module = AppModule.IMPLANTS,
                jalaliDate = imp.healingDateJalali.ifBlank { imp.surgeryDateJalali },
                urgent = false
            )
        }

        rems.filter { !it.completed }.forEach { r ->
            alerts += SmartAlert(
                id = "rem_${r.id}",
                title = r.title,
                subtitle = "${DentalLabels.labelFor(DentalLabels.reminderCategories, r.category)} • ${r.daysBefore} روز قبل",
                module = AppModule.REMINDERS,
                jalaliDate = r.targetDateJalali,
                urgent = r.priority == "URGENT" || r.priority == "HIGH"
            )
        }

        appts.filter { it.jalaliDate == todayStr && it.status != "COMPLETED" && it.status != "CANCELLED" }
            .forEach { a ->
                alerts += SmartAlert(
                    id = "appt_${a.id}",
                    title = "نوبت امروز ساعت ${a.timeSlot} — ${a.patientName}",
                    subtitle = "${a.serviceTitle} با ${a.doctorName}",
                    module = AppModule.APPOINTMENTS,
                    jalaliDate = a.jalaliDate,
                    urgent = false
                )
            }

        alerts.sortedByDescending { it.urgent }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearFeedback() { _feedbackMessage.value = null }
    fun clearError() { _errorBanner.value = null }

    fun findPatientByPhone(phoneInput: String): Patient? {
        val clean = phoneInput.filter { it.isDigit() }.takeLast(10)
        if (clean.length < 4) return null
        return patients.value.firstOrNull { p ->
            val pClean = p.phone.filter { it.isDigit() }
            pClean.endsWith(clean) || pClean.contains(clean)
        }
    }

    fun switchActiveStaff(staffId: String) {
        viewModelScope.launch {
            repository.updateProfile(mapOf("activeStaffId" to staffId))
                .onSuccess { _feedbackMessage.value = "پروفایل فعال کاربر تغییر یافت" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun updateBackupSchedule(schedule: String) {
        viewModelScope.launch {
            repository.updateProfile(mapOf("backupSchedule" to schedule))
                .onSuccess { _feedbackMessage.value = "زمان‌بندی بک‌آپ ابری ذخیره شد" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun savePatient(patient: Patient, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePatient(patient)
                .onSuccess {
                    _feedbackMessage.value = "پرونده بیمار ثبت و همگام‌سازی شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "خطا در ذخیره پرونده" }
        }
    }

    fun updatePatientStage(patientId: String, stage: String) {
        viewModelScope.launch {
            repository.updatePatientStage(patientId, stage)
                .onSuccess { _feedbackMessage.value = "مرحله روند بیمار به‌روز شد" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun updatePatientPalmer(patientId: String, chart: Map<String, String>) {
        viewModelScope.launch {
            repository.updatePatientPalmer(patientId, chart)
                .onSuccess { _feedbackMessage.value = "چارت پالمر بیمار ذخیره شد" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveAppointment(appt: Appointment, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAppointment(appt)
                .onSuccess {
                    _feedbackMessage.value = "نوبت در تقویم شمسی ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun updateAppointmentStatus(id: String, status: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(id, status)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveTreatment(tr: TreatmentRecord, existing: TreatmentRecord? = null, onDone: () -> Unit = {}) {
        val currentStaff = activeStaff.value
        if (existing != null && existing.priceLocked && !currentStaff.canEditPrices && currentStaff.role != "MANAGER") {
            _errorBanner.value = "تغییر قیمت ثبت‌شده فقط با دسترسی مدیر (دکتر مهدی امیری) مجاز است."
            return
        }
        viewModelScope.launch {
            val enriched = tr.copy(
                createdByRole = if (existing == null) currentStaff.role else existing.createdByRole,
                priceLocked = if (currentStaff.role == "SECRETARY") true else tr.priceLocked
            )
            repository.saveTreatment(enriched)
                .onSuccess {
                    _feedbackMessage.value = "درمان ثبت و با تمام دستگاه‌ها همگام‌سازی شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun updateTreatmentStage(id: String, stage: String) {
        viewModelScope.launch {
            repository.updateTreatmentStage(id, stage)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveLabOrder(order: LabOrder, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveLabOrder(order)
                .onSuccess {
                    _feedbackMessage.value = "سفارش لابراتوار ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun advanceLabStage(order: LabOrder) {
        val stages = DentalLabels.labStages.map { it.first }
        val idx = stages.indexOf(order.stage)
        val next = stages.getOrElse(idx + 1) { stages.last() }
        val receiveDate = if (next == "RECEIVED" || next == "DELIVERED") JalaliCalendar.today().toIsoString() else null
        viewModelScope.launch {
            repository.updateLabStage(order.id, next, receiveDate)
                .onSuccess { _feedbackMessage.value = "مرحله لابراتوار به «${DentalLabels.labelFor(DentalLabels.labStages, next)}» ارتقا یافت" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveImplant(imp: ImplantCase, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveImplant(imp)
                .onSuccess {
                    _feedbackMessage.value = "پرونده ایمپلنت ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun advanceImplantStage(imp: ImplantCase) {
        val stages = DentalLabels.implantStages.map { it.first }
        val idx = stages.indexOf(imp.stage)
        val next = stages.getOrElse(idx + 1) { stages.last() }
        viewModelScope.launch {
            repository.updateImplantStage(imp.id, next)
                .onSuccess { _feedbackMessage.value = "مرحله ایمپلنت به «${DentalLabels.labelFor(DentalLabels.implantStages, next)}» تغییر یافت" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveFinancial(fin: FinancialRecord, existing: FinancialRecord? = null, onDone: () -> Unit = {}) {
        val currentStaff = activeStaff.value
        if (existing != null && !currentStaff.canEditPrices && currentStaff.role != "MANAGER") {
            _errorBanner.value = "ویرایش مبلغ مالی ثبت‌شده فقط برای مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            repository.saveFinancial(fin)
                .onSuccess {
                    _feedbackMessage.value = "سند مالی ذخیره شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun settleFinancial(fin: FinancialRecord) {
        viewModelScope.launch {
            repository.settleFinancial(fin.id, fin.totalAmount)
                .onSuccess { _feedbackMessage.value = "تراکنش تسویه کامل شد" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveInventory(item: InventoryItem, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveInventoryItem(item)
                .onSuccess {
                    _feedbackMessage.value = "کالای انبار ذخیره شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun adjustInventory(item: InventoryItem, delta: Long) {
        val next = (item.quantity + delta).coerceAtLeast(0L)
        viewModelScope.launch {
            repository.adjustInventoryQuantity(item.id, next)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveReminder(rem: ReminderItem, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveReminder(rem)
                .onSuccess {
                    _feedbackMessage.value = "یادآوری هوشمند ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun toggleReminder(rem: ReminderItem) {
        viewModelScope.launch {
            repository.toggleReminder(rem.id, !rem.completed)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveMessage(msg: MessageCampaign, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMessage(msg)
                .onSuccess {
                    _feedbackMessage.value = "پیام / کمپین ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveStaff(member: StaffMember, onDone: () -> Unit = {}) {
        if (!activeStaff.value.canManageStaff && activeStaff.value.role != "MANAGER") {
            _errorBanner.value = "مدیریت پرسنل و سطح دسترسی فقط مخصوص مدیر است."
            return
        }
        viewModelScope.launch {
            repository.saveStaff(member)
                .onSuccess {
                    _feedbackMessage.value = "اطلاعات پرسنل و دسترسی‌ها ذخیره شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun saveServiceItem(item: DentalServiceItem, onDone: () -> Unit = {}) {
        if (!activeStaff.value.canEditPrices && activeStaff.value.role != "MANAGER") {
            _errorBanner.value = "تغییر تعرفه خدمات فقط مخصوص مدیر است."
            return
        }
        viewModelScope.launch {
            repository.saveServiceItem(item)
                .onSuccess {
                    _feedbackMessage.value = "الگوی درمان در کیوبانک ذخیره شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun applyQBankTemplatesToPatient(
        templates: List<DentalServiceItem>,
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
        notes: String,
        onDone: () -> Unit = {}
    ) {
        if (templates.isEmpty()) {
            _errorBanner.value = "حداقل یک الگوی درمان از کیوبانک انتخاب کنید."
            return
        }
        val resolvedName = patient?.fullName?.takeIf { it.isNotBlank() } ?: manualPatientName.trim()
        if (resolvedName.isBlank()) {
            _errorBanner.value = "انتخاب یا وارد کردن نام بیمار الزامی است."
            return
        }
        val todayIso = JalaliCalendar.today().toIsoString()
        val currentStaff = activeStaff.value
        val sumDefaultPrices = templates.sumOf { it.defaultPrice }.coerceAtLeast(0L)
        val totalBase = manualTotalOverride?.coerceAtLeast(0L) ?: sumDefaultPrices
        val totalDiscount = discountAmount.coerceIn(0L, totalBase)
        val totalFinal = (totalBase - totalDiscount).coerceAtLeast(0L)

        viewModelScope.launch {
            var allOk = true
            templates.forEachIndexed { idx, srv ->
                val itemBase = if (idx == 0 && manualTotalOverride != null && templates.size == 1) {
                    manualTotalOverride
                } else {
                    srv.defaultPrice
                }
                val itemDiscount = if (idx == 0) totalDiscount.coerceAtMost(itemBase) else 0L
                val itemFinal = (itemBase - itemDiscount).coerceAtLeast(0L)
                val record = TreatmentRecord(
                    patientId = patient?.id ?: "direct",
                    patientName = resolvedName,
                    patientFileNumber = patient?.fileNumber ?: "",
                    doctorName = doctorName.ifBlank { "دکتر مهدی امیری" },
                    palmerQuadrant = quadrant,
                    toothNumber = toothNumber.coerceIn(1L, 8L),
                    serviceCategory = srv.category,
                    serviceName = srv.name,
                    basePrice = itemBase,
                    discount = itemDiscount,
                    finalPrice = itemFinal,
                    labCost = srv.defaultLabCost,
                    jalaliDate = todayIso,
                    stage = "IN_PROGRESS",
                    notes = notes,
                    priceLocked = currentStaff.role == "SECRETARY",
                    createdByRole = currentStaff.role
                )
                val res = repository.saveTreatment(record)
                if (res.isFailure) {
                    allOk = false
                    _errorBanner.value = res.exceptionOrNull()?.localizedMessage ?: "خطا در ثبت درمان کیوبانک"
                }
            }

            if (patient != null && patient.id.isNotBlank()) {
                val updatedChart = patient.palmerChart.toMutableMap()
                updatedChart["${quadrant}_$toothNumber"] = templates.joinToString(" + ") { it.name }.take(80)
                repository.updatePatientPalmer(patient.id, updatedChart)
            }

            if (createFinancialEntry && totalFinal > 0L) {
                val paid = paidNowAmount.coerceIn(0L, totalFinal)
                val status = when {
                    paid >= totalFinal -> "PAID"
                    paid > 0L -> "PARTIAL"
                    else -> "PENDING"
                }
                val fin = FinancialRecord(
                    patientId = patient?.id ?: "direct",
                    patientName = resolvedName,
                    patientFileNumber = patient?.fileNumber ?: "",
                    doctorName = doctorName.ifBlank { "دکتر مهدی امیری" },
                    treatmentSummary = templates.joinToString("، ") { it.name }.take(190),
                    palmerTooth = "$quadrant-$toothNumber",
                    paymentType = paymentType,
                    totalAmount = totalFinal,
                    paidAmount = paid,
                    dueDateJalali = todayIso,
                    status = status,
                    reminderDaysBefore = 3L,
                    notes = notes.ifBlank { "ثبت سریع از کیوبانک درمان" }
                )
                repository.saveFinancial(fin)
            }

            if (allOk) {
                _feedbackMessage.value = "${templates.size} الگوی درمان به پرونده «$resolvedName» اضافه شد"
                onDone()
            }
        }
    }

    fun saveLabDirectory(lab: DentalLabDirectory, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveLabDirectory(lab)
                .onSuccess {
                    _feedbackMessage.value = "لابراتوار در لیست ثبت شد"
                    onDone()
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun deleteItem(collection: String, docId: String) {
        if (!activeStaff.value.canDeleteRecords && activeStaff.value.role != "MANAGER") {
            _errorBanner.value = "حذف اطلاعات فقط با دسترسی مدیر امکان‌پذیر است."
            return
        }
        viewModelScope.launch {
            repository.deleteDoc(collection, docId)
                .onSuccess { _feedbackMessage.value = "رکورد حذف شد" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val json = BackupManager.buildBackupJson(
                patients = patients.value,
                appointments = appointments.value,
                treatments = treatments.value,
                labOrders = labOrders.value,
                implants = implants.value,
                financials = financials.value,
                inventory = inventory.value,
                reminders = reminders.value,
                services = services.value,
                labs = labsDirectory.value
            )
            BackupManager.writeToUri(context, uri, json)
                .onSuccess {
                    repository.updateProfile(mapOf("lastBackupJalali" to JalaliCalendar.todayFullLabel()))
                    _feedbackMessage.value = "فایل بک‌آپ کامل با موفقیت ذخیره شد (لوکال / گوگل درایو)"
                }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "خطا در ذخیره بک‌آپ" }
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            BackupManager.readFromUri(context, uri)
                .onSuccess { rawJson ->
                    try {
                        val root = JSONObject(rawJson)
                        var restored = 0
                        root.optJSONArray("patients")?.let { arr ->
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                val chartMap = mutableMapOf<String, String>()
                                o.optJSONObject("palmerChart")?.let { c ->
                                    val keys = c.keys()
                                    while (keys.hasNext()) {
                                        val k = keys.next()
                                        chartMap[k] = c.optString(k)
                                    }
                                }
                                repository.savePatient(
                                    Patient(
                                        fileNumber = o.optString("fileNumber"),
                                        fullName = o.optString("fullName"),
                                        phone = o.optString("phone"),
                                        nationalId = o.optString("nationalId"),
                                        birthDateJalali = o.optString("birthDateJalali"),
                                        gender = o.optString("gender", "FEMALE"),
                                        bloodType = o.optString("bloodType"),
                                        allergies = o.optString("allergies"),
                                        medicalNotes = o.optString("medicalNotes"),
                                        assignedDoctorName = o.optString("assignedDoctorName"),
                                        activeStage = o.optString("activeStage", "INTAKE"),
                                        totalBilled = o.optLong("totalBilled"),
                                        totalPaid = o.optLong("totalPaid"),
                                        palmerChart = chartMap
                                    )
                                )
                                restored++
                            }
                        }
                        root.optJSONArray("inventory")?.let { arr ->
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                repository.saveInventoryItem(
                                    InventoryItem(
                                        name = o.optString("name"),
                                        category = o.optString("category"),
                                        brand = o.optString("brand"),
                                        unit = o.optString("unit", "عدد"),
                                        quantity = o.optLong("quantity"),
                                        minThreshold = o.optLong("minThreshold", 5L),
                                        unitPrice = o.optLong("unitPrice"),
                                        expiryDateJalali = o.optString("expiryDateJalali"),
                                        supplierName = o.optString("supplierName")
                                    )
                                )
                                restored++
                            }
                        }
                        _feedbackMessage.value = "بازیابی بک‌آپ انجام شد ($restored رکورد بازیابی شد)"
                    } catch (e: Exception) {
                        _errorBanner.value = "ساختار فایل بک‌آپ نامعتبر است: ${e.localizedMessage}"
                    }
                }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "خطا در خواندن فایل بک‌آپ" }
        }
    }
}
