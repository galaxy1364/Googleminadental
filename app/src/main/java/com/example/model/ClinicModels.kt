package com.example.model

import androidx.annotation.Keep
import com.example.ui.theme.ModulePalette
import com.example.ui.theme.ModulePalettes
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppModule(
    val titleFa: String,
    val subtitleFa: String,
    val palette: ModulePalette
) {
    DASHBOARD("داشبورد", "نمای زنده مطب", ModulePalettes.Dashboard),
    APPOINTMENTS("نوبت‌دهی", "صف و ویزیت روزانه", ModulePalettes.Appointments),
    PATIENTS("بیماران", "پرونده و چارت پالمر", ModulePalettes.Patients),
    TREATMENTS("درمان", "ثبت خدمات و تعرفه", ModulePalettes.Treatments),
    QBANK("کیوبانک درمان", "الگوهای ثابت و افزودن سریع", ModulePalettes.QBank),
    LAB("لابراتوار", "ارسال و دریافت پروتز", ModulePalettes.Lab),
    IMPLANTS("ایمپلنت", "جراحی تا تحویل", ModulePalettes.Implants),
    FINANCIALS("مالی و چک", "اقساط، صیادی و سهم پزشک", ModulePalettes.Financials),
    CALENDAR("تقویم ایرانی", "مدیریت جامع شمسی", ModulePalettes.Calendar),
    REMINDERS("یادآوری", "هشدار چندروز قبل", ModulePalettes.Reminders),
    INVENTORY("انبار", "موجودی و آلارم کمبود", ModulePalettes.Inventory),
    MESSAGES("پیام‌ها", "پیگیری و پیامک بیمار", ModulePalettes.Messages),
    MARKETING("تبلیغات", "کمپین و باشگاه بیماران", ModulePalettes.Marketing),
    AI_ASSISTANT("هوش مصنوعی", "دستیار بالینی مینادنتال", ModulePalettes.AiAssistant),
    SETTINGS("تنظیمات", "تعرفه، پرسنل و بک‌آپ", ModulePalettes.Settings),
    MORE("بیشتر", "همه ماژول‌های مطب", ModulePalettes.More)
}

enum class DockTab(val module: AppModule, val labelFa: String) {
    HOME(AppModule.DASHBOARD, "داشبورد"),
    CALENDAR(AppModule.CALENDAR, "تقویم"),
    PATIENTS(AppModule.PATIENTS, "بیماران"),
    FINANCIALS(AppModule.FINANCIALS, "مالی"),
    MORE(AppModule.MORE, "بیشتر")
}

@Keep
@IgnoreExtraProperties
data class ClinicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clinicName: String = "کلینیک دندانپزشکی مینادنتال",
    val managerName: String = "دکتر مهدی امیری",
    val managerEmail: String = "",
    val activeStaffId: String = "",
    val backupSchedule: String = "REALTIME",
    val lastBackupJalali: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Patient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileNumber: String = "",
    val fullName: String = "",
    val phone: String = "",
    val nationalId: String = "",
    val birthDateJalali: String = "",
    val gender: String = "FEMALE",
    val bloodType: String = "",
    val allergies: String = "",
    val medicalNotes: String = "",
    val assignedDoctorName: String = "دکتر مهدی امیری",
    val activeStage: String = "INTAKE",
    val totalBilled: Long = 0L,
    val totalPaid: Long = 0L,
    val palmerChart: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingBalance: Long get() = (totalBilled - totalPaid).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientPhone: String = "",
    val doctorName: String = "دکتر مهدی امیری",
    val jalaliDate: String = "",
    val timeSlot: String = "10:00",
    val durationMinutes: Long = 30L,
    val serviceTitle: String = "",
    val status: String = "SCHEDULED",
    val notes: String = "",
    val reminderDaysBefore: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TreatmentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientFileNumber: String = "",
    val doctorName: String = "دکتر مهدی امیری",
    val palmerQuadrant: String = "UR",
    val toothNumber: Long = 1L,
    val serviceCategory: String = "",
    val serviceName: String = "",
    val basePrice: Long = 0L,
    val discount: Long = 0L,
    val finalPrice: Long = 0L,
    val labCost: Long = 0L,
    val jalaliDate: String = "",
    val stage: String = "IN_PROGRESS",
    val notes: String = "",
    val priceLocked: Boolean = false,
    val createdByRole: String = "MANAGER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LabOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientFileNumber: String = "",
    val doctorName: String = "دکتر مهدی امیری",
    val labName: String = "",
    val labType: String = "FIXED",
    val prosthesisType: String = "",
    val palmerTooth: String = "UR-6",
    val shade: String = "A2",
    val sendDateJalali: String = "",
    val dueDateJalali: String = "",
    val receiveDateJalali: String = "",
    val cost: Long = 0L,
    val stage: String = "ORDERED",
    val reminderDaysBefore: Long = 2L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImplantCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientFileNumber: String = "",
    val doctorName: String = "دکتر مهدی امیری",
    val palmerTooth: String = "LL-6",
    val brandSystem: String = "Straumann",
    val fixtureSize: String = "4.1x10mm",
    val surgeryDateJalali: String = "",
    val healingDateJalali: String = "",
    val impressionDateJalali: String = "",
    val labOrderDateJalali: String = "",
    val deliveryDateJalali: String = "",
    val stage: String = "SURGERY",
    val reminderDaysBefore: Long = 3L,
    val totalCost: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientFileNumber: String = "",
    val doctorName: String = "دکتر مهدی امیری",
    val treatmentSummary: String = "",
    val palmerTooth: String = "",
    val paymentType: String = "CASH",
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val dueDateJalali: String = "",
    val chequeNumber: String = "",
    val chequeBank: String = "",
    val sayadiId: String = "",
    val installmentIndex: Long = 1L,
    val installmentTotal: Long = 1L,
    val status: String = "PENDING",
    val reminderDaysBefore: Long = 3L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingAmount: Long get() = (totalAmount - paidAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val brand: String = "",
    val unit: String = "عدد",
    val quantity: Long = 0L,
    val minThreshold: Long = 5L,
    val unitPrice: Long = 0L,
    val expiryDateJalali: String = "",
    val supplierName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lowStock: Boolean get() = quantity <= minThreshold
}

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "APPOINTMENT",
    val patientId: String = "",
    val patientName: String = "",
    val targetDateJalali: String = "",
    val daysBefore: Long = 2L,
    val priority: String = "NORMAL",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MessageCampaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val channel: String = "SMS",
    val audienceType: String = "PATIENT",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val scheduledDateJalali: String = "",
    val status: String = "DRAFT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val role: String = "DOCTOR",
    val email: String = "",
    val phone: String = "",
    val pinCode: String = "1234",
    val compensationModel: String = "HALF_AFTER_LAB",
    val commissionPercent: Long = 50L,
    val fixedFeeAmount: Long = 0L,
    val canEditPrices: Boolean = false,
    val canDeleteRecords: Boolean = false,
    val canViewFinancials: Boolean = false,
    val canManageStaff: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DentalServiceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val name: String = "",
    val defaultPrice: Long = 0L,
    val defaultLabCost: Long = 0L,
    val defaultDurationMinutes: Long = 30L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DentalLabDirectory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val specialty: String = "BOTH",
    val phone: String = "",
    val contactPerson: String = "",
    val address: String = "",
    val avgTurnaroundDays: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DoctorShareSummary(
    val doctorName: String,
    val role: String,
    val compensationModel: String,
    val commissionPercent: Long,
    val fixedFeeAmount: Long,
    val treatmentCount: Int,
    val grossProduction: Long,
    val totalLabCost: Long,
    val doctorShare: Long,
    val clinicShare: Long
)

data class SmartAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val module: AppModule,
    val jalaliDate: String,
    val urgent: Boolean
)

object DentalLabels {
    val patientStages = listOf(
        "INTAKE" to "پذیرش",
        "EXAM" to "معاینه",
        "TREATMENT" to "درمان",
        "LAB" to "لابراتوار",
        "IMPLANT" to "ایمپلنت",
        "COMPLETED" to "تکمیل"
    )

    val treatmentStages = listOf(
        "PLANNING" to "طرح درمان",
        "IN_PROGRESS" to "در حال انجام",
        "LAB_SENT" to "ارسال لابراتوار",
        "COMPLETED" to "تکمیل شده"
    )

    val labStages = listOf(
        "ORDERED" to "ثبت سفارش",
        "SENT" to "ارسال شد",
        "TRY_IN" to "پرو (Try-in)",
        "RECEIVED" to "دریافت شد",
        "DELIVERED" to "تحویل بیمار"
    )

    val implantStages = listOf(
        "SURGERY" to "جراحی فیکسچر",
        "HEALING" to "بستن هیلینگ",
        "IMPRESSION" to "قالب‌گیری",
        "LAB_ORDER" to "سفارش لابراتوار",
        "RECEIVED" to "دریافت روکش",
        "DELIVERED" to "تحویل نهایی"
    )

    val appointmentStatuses = listOf(
        "SCHEDULED" to "رزرو شده",
        "CONFIRMED" to "تأیید شده",
        "IN_CHAIR" to "روی یونیت",
        "COMPLETED" to "انجام شد",
        "CANCELLED" to "لغو شده"
    )

    val paymentTypes = listOf(
        "CASH" to "نقدی",
        "CARD" to "کارتخوان",
        "INSTALLMENT" to "قسطی",
        "CHEQUE" to "چک صیادی",
        "GUARANTEE_CHEQUE" to "چک ضمانت"
    )

    val financialStatuses = listOf(
        "PENDING" to "در انتظار",
        "PARTIAL" to "پرداخت جزئی",
        "PAID" to "تسویه شد",
        "OVERDUE" to "معوقه",
        "RETURNED" to "برگشتی"
    )

    val staffRoles = listOf(
        "MANAGER" to "مدیر و پزشک ارشد",
        "DOCTOR" to "پزشک همکار",
        "SECRETARY" to "منشی",
        "ASSISTANT" to "دستیار کنار یونیت"
    )

    val compensationModels = listOf(
        "HALF_AFTER_LAB" to "نصف پس از کسر لابراتوار",
        "FIXED_PER_TREATMENT" to "دستمزد ثابت هر درمان",
        "PERCENTAGE" to "درصدی دلخواه"
    )

    val reminderCategories = listOf(
        "APPOINTMENT" to "نوبت بیمار",
        "CHEQUE" to "سررسید چک",
        "DEBT" to "بدهی و قسط",
        "IMPLANT" to "مرحله ایمپلنت",
        "LAB" to "ارسال/دریافت لابراتوار",
        "FOLLOW_UP" to "پیگیری پس از درمان",
        "INVENTORY" to "کمبود انبار"
    )

    fun labelFor(pairs: List<Pair<String, String>>, code: String): String =
        pairs.firstOrNull { it.first == code }?.second ?: code

    fun palmerDisplay(quadrant: String, tooth: Long): String {
        val symbol = when (quadrant) {
            "UR" -> "┘"
            "UL" -> "└"
            "LR" -> "┐"
            "LL" -> "┌"
            else -> ""
        }
        val quadFa = when (quadrant) {
            "UR" -> "بالا راست"
            "UL" -> "بالا چپ"
            "LR" -> "پایین راست"
            "LL" -> "پایین چپ"
            else -> quadrant
        }
        return "$symbol$tooth ($quadFa)"
    }
}
