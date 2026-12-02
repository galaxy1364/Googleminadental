package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ClinicRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("ابتدا با حساب گوگل وارد مینادنتال شوید.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        collectionName: String
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userRoot(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<ClinicProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userRoot(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ClinicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePatients(): Flow<List<Patient>> = observeSubcollection("patients")
    fun observeAppointments(): Flow<List<Appointment>> = observeSubcollection("appointments")
    fun observeTreatments(): Flow<List<TreatmentRecord>> = observeSubcollection("treatments")
    fun observeLabOrders(): Flow<List<LabOrder>> = observeSubcollection("labOrders")
    fun observeImplants(): Flow<List<ImplantCase>> = observeSubcollection("implants")
    fun observeFinancials(): Flow<List<FinancialRecord>> = observeSubcollection("financials")
    fun observeInventory(): Flow<List<InventoryItem>> = observeSubcollection("inventory")
    fun observeReminders(): Flow<List<ReminderItem>> = observeSubcollection("reminders")
    fun observeMessages(): Flow<List<MessageCampaign>> = observeSubcollection("messages")
    fun observeStaff(): Flow<List<StaffMember>> = observeSubcollection("staff")
    fun observeServices(): Flow<List<DentalServiceItem>> = observeSubcollection("services")
    fun observeLabsDirectory(): Flow<List<DentalLabDirectory>> = observeSubcollection("labs")

    /**
     * Initializes the clinic root profile and default manager/tariff catalog on first login
     * without injecting fake patient records.
     */
    suspend fun ensureClinicInitialized(userEmail: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val rootRef = userRoot(uid)
        return try {
            val snap = rootRef.get().await()
            if (!snap.exists()) {
                val managerEmail = userEmail?.takeIf { it.isNotBlank() } ?: "mehdi.amiri19851364@gmail.com"
                val profilePayload = mapOf(
                    "userId" to uid,
                    "clinicName" to "کلینیک دندانپزشکی مینادنتال",
                    "managerName" to "دکتر مهدی امیری",
                    "managerEmail" to managerEmail,
                    "activeStaffId" to "manager_mehdi",
                    "backupSchedule" to "REALTIME",
                    "lastBackupJalali" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                rootRef.set(profilePayload).await()

                // Seed clinic manager account (Dr. Mehdi Amiri)
                val managerStaff = mapOf(
                    "userId" to uid,
                    "fullName" to "دکتر مهدی امیری",
                    "role" to "MANAGER",
                    "email" to managerEmail,
                    "phone" to "09120000000",
                    "pinCode" to "1364",
                    "compensationModel" to "PERCENTAGE",
                    "commissionPercent" to 100L,
                    "fixedFeeAmount" to 0L,
                    "canEditPrices" to true,
                    "canDeleteRecords" to true,
                    "canViewFinancials" to true,
                    "canManageStaff" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                rootRef.collection("staff").document("manager_mehdi").set(managerStaff).await()

                // Seed base clinical tariff catalog so treatments can auto-fill standard prices
                val defaultServices = listOf(
                    Triple("درمان ریشه", "عصب‌کشی دندان تک‌کاناله", Triple(4500000L, 0L, 45L)),
                    Triple("درمان ریشه", "عصب‌کشی دندان مولر (۳-۴ کاناله)", Triple(6800000L, 0L, 60L)),
                    Triple("ترمیمی و زیبایی", "ترمیم کامپوزیت نوری", Triple(2800000L, 0L, 30L)),
                    Triple("ترمیمی و زیبایی", "ونیر کامپوزیت زیبایی (هر واحد)", Triple(4200000L, 0L, 45L)),
                    Triple("ایمپلنت و جراحی", "جراحی فیکسچر ایمپلنت کره‌ای", Triple(18500000L, 4200000L, 60L)),
                    Triple("پروتز ثابت", "روکش تمام سرامیک زیرکونیا", Triple(6500000L, 2100000L, 40L)),
                    Triple("عمومی و پیشگیری", "جرم‌گیری و بروساژ دو فک", Triple(1800000L, 0L, 30L))
                )
                defaultServices.forEachIndexed { idx, (cat, name, specs) ->
                    val srvPayload = mapOf(
                        "userId" to uid,
                        "category" to cat,
                        "name" to name,
                        "defaultPrice" to specs.first,
                        "defaultLabCost" to specs.second,
                        "defaultDurationMinutes" to specs.third,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    rootRef.collection("services").document("srv_default_$idx").set(srvPayload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rootRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = userRoot(uid)
        return try {
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Generic Safe CRUD helpers (never include "id", always filter null optional values) ---
    private suspend fun createDoc(
        collection: String,
        fields: Map<String, Any?>,
        explicitId: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val colRef = userRoot(uid).collection(collection)
        val docRef = if (explicitId != null && explicitId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            colRef.document(explicitId)
        } else {
            colRef.document()
        }
        return try {
            val clean = fields.filterValues { it != null }.toMutableMap()
            clean["userId"] = uid
            clean["createdAt"] = FieldValue.serverTimestamp()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            docRef.set(clean).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun updateDoc(
        collection: String,
        docId: String,
        fields: Map<String, Any?>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        require(docId.isNotBlank()) { "Document ID cannot be blank" }
        val docRef = userRoot(uid).collection(collection).document(docId)
        return try {
            val clean = fields.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (docId.isBlank()) return Result.failure(IllegalArgumentException("شناسه معتبر نیست"))
        val docRef = userRoot(uid).collection(collection).document(docId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Patients ---
    suspend fun savePatient(patient: Patient): Result<String> {
        val fileNo = patient.fileNumber.trim().take(40).ifBlank { "MD-${System.currentTimeMillis() % 100000}" }
        val name = patient.fullName.trim().take(120)
        val phone = patient.phone.trim().take(24)
        if (name.isEmpty() || phone.length < 4) {
            return Result.failure(IllegalArgumentException("نام بیمار و شماره تماس معتبر الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "fileNumber" to fileNo,
            "fullName" to name,
            "phone" to phone,
            "nationalId" to patient.nationalId.trim().take(20),
            "birthDateJalali" to patient.birthDateJalali.trim().take(20),
            "gender" to if (patient.gender == "MALE") "MALE" else "FEMALE",
            "bloodType" to patient.bloodType.trim().take(10),
            "allergies" to patient.allergies.trim().take(300),
            "medicalNotes" to patient.medicalNotes.trim().take(1000),
            "assignedDoctorName" to patient.assignedDoctorName.trim().take(120),
            "activeStage" to patient.activeStage,
            "totalBilled" to patient.totalBilled.coerceAtLeast(0L),
            "totalPaid" to patient.totalPaid.coerceAtLeast(0L),
            "palmerChart" to patient.palmerChart.entries.take(64).associate { it.key to it.value }
        )
        return if (patient.id.isBlank()) {
            createDoc("patients", fields)
        } else {
            updateDoc("patients", patient.id, fields).map { patient.id }
        }
    }

    suspend fun updatePatientStage(patientId: String, stage: String): Result<Unit> =
        updateDoc("patients", patientId, mapOf("activeStage" to stage))

    suspend fun updatePatientPalmer(patientId: String, chart: Map<String, String>): Result<Unit> =
        updateDoc("patients", patientId, mapOf("palmerChart" to chart.entries.take(64).associate { it.key to it.value }))

    // --- Appointments ---
    suspend fun saveAppointment(appt: Appointment): Result<String> {
        val pName = appt.patientName.trim().take(120)
        val docName = appt.doctorName.trim().take(120).ifBlank { "دکتر مهدی امیری" }
        val service = appt.serviceTitle.trim().take(140).ifBlank { "ویزیت و معاینه" }
        if (pName.isEmpty()) return Result.failure(IllegalArgumentException("نام بیمار الزامی است"))
        val fields = mapOf<String, Any?>(
            "patientId" to appt.patientId.ifBlank { "walkin" }.take(128),
            "patientName" to pName,
            "patientPhone" to appt.patientPhone.trim().take(24),
            "doctorName" to docName,
            "jalaliDate" to appt.jalaliDate.trim().take(20),
            "timeSlot" to appt.timeSlot.trim().take(16).ifBlank { "10:00" },
            "durationMinutes" to appt.durationMinutes.coerceIn(5L, 480L),
            "serviceTitle" to service,
            "status" to appt.status,
            "notes" to appt.notes.trim().take(600),
            "reminderDaysBefore" to appt.reminderDaysBefore.coerceIn(0L, 90L)
        )
        return if (appt.id.isBlank()) createDoc("appointments", fields)
        else updateDoc("appointments", appt.id, fields).map { appt.id }
    }

    suspend fun updateAppointmentStatus(id: String, status: String): Result<Unit> =
        updateDoc("appointments", id, mapOf("status" to status))

    // --- Treatments ---
    suspend fun saveTreatment(tr: TreatmentRecord): Result<String> {
        if (tr.patientName.isBlank() || tr.serviceName.isBlank()) {
            return Result.failure(IllegalArgumentException("بیمار و نوع درمان الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "patientId" to tr.patientId.ifBlank { "direct" }.take(128),
            "patientName" to tr.patientName.trim().take(120),
            "patientFileNumber" to tr.patientFileNumber.trim().take(40),
            "doctorName" to tr.doctorName.trim().take(120).ifBlank { "دکتر مهدی امیری" },
            "palmerQuadrant" to tr.palmerQuadrant,
            "toothNumber" to tr.toothNumber.coerceIn(1L, 8L),
            "serviceCategory" to tr.serviceCategory.trim().take(80).ifBlank { "عمومی" },
            "serviceName" to tr.serviceName.trim().take(140),
            "basePrice" to tr.basePrice.coerceAtLeast(0L),
            "discount" to tr.discount.coerceAtLeast(0L),
            "finalPrice" to tr.finalPrice.coerceAtLeast(0L),
            "labCost" to tr.labCost.coerceAtLeast(0L),
            "jalaliDate" to tr.jalaliDate.trim().take(20),
            "stage" to tr.stage,
            "notes" to tr.notes.trim().take(600),
            "priceLocked" to tr.priceLocked,
            "createdByRole" to tr.createdByRole
        )
        return if (tr.id.isBlank()) createDoc("treatments", fields)
        else updateDoc("treatments", tr.id, fields).map { tr.id }
    }

    suspend fun updateTreatmentStage(id: String, stage: String): Result<Unit> =
        updateDoc("treatments", id, mapOf("stage" to stage))

    // --- Lab Orders ---
    suspend fun saveLabOrder(order: LabOrder): Result<String> {
        if (order.patientName.isBlank() || order.labName.isBlank() || order.prosthesisType.isBlank()) {
            return Result.failure(IllegalArgumentException("بیمار، نام لابراتوار و نوع پروتز الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "patientId" to order.patientId.ifBlank { "direct" }.take(128),
            "patientName" to order.patientName.trim().take(120),
            "patientFileNumber" to order.patientFileNumber.trim().take(40),
            "doctorName" to order.doctorName.trim().take(120).ifBlank { "دکتر مهدی امیری" },
            "labName" to order.labName.trim().take(120),
            "labType" to order.labType,
            "prosthesisType" to order.prosthesisType.trim().take(120),
            "palmerTooth" to order.palmerTooth.trim().take(30).ifBlank { "UR-6" },
            "shade" to order.shade.trim().take(20),
            "sendDateJalali" to order.sendDateJalali.trim().take(20),
            "dueDateJalali" to order.dueDateJalali.trim().take(20),
            "receiveDateJalali" to order.receiveDateJalali.trim().take(20),
            "cost" to order.cost.coerceAtLeast(0L),
            "stage" to order.stage,
            "reminderDaysBefore" to order.reminderDaysBefore.coerceIn(0L, 90L),
            "notes" to order.notes.trim().take(600)
        )
        return if (order.id.isBlank()) createDoc("labOrders", fields)
        else updateDoc("labOrders", order.id, fields).map { order.id }
    }

    suspend fun updateLabStage(id: String, stage: String, receiveDate: String? = null): Result<Unit> {
        val m = mutableMapOf<String, Any?>("stage" to stage)
        if (!receiveDate.isNullOrBlank()) m["receiveDateJalali"] = receiveDate
        return updateDoc("labOrders", id, m)
    }

    // --- Implants ---
    suspend fun saveImplant(imp: ImplantCase): Result<String> {
        if (imp.patientName.isBlank() || imp.brandSystem.isBlank()) {
            return Result.failure(IllegalArgumentException("نام بیمار و سیستم ایمپلنت الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "patientId" to imp.patientId.ifBlank { "direct" }.take(128),
            "patientName" to imp.patientName.trim().take(120),
            "patientFileNumber" to imp.patientFileNumber.trim().take(40),
            "doctorName" to imp.doctorName.trim().take(120).ifBlank { "دکتر مهدی امیری" },
            "palmerTooth" to imp.palmerTooth.trim().take(30).ifBlank { "LL-6" },
            "brandSystem" to imp.brandSystem.trim().take(80),
            "fixtureSize" to imp.fixtureSize.trim().take(40),
            "surgeryDateJalali" to imp.surgeryDateJalali.trim().take(20),
            "healingDateJalali" to imp.healingDateJalali.trim().take(20),
            "impressionDateJalali" to imp.impressionDateJalali.trim().take(20),
            "labOrderDateJalali" to imp.labOrderDateJalali.trim().take(20),
            "deliveryDateJalali" to imp.deliveryDateJalali.trim().take(20),
            "stage" to imp.stage,
            "reminderDaysBefore" to imp.reminderDaysBefore.coerceIn(0L, 180L),
            "totalCost" to imp.totalCost.coerceAtLeast(0L),
            "notes" to imp.notes.trim().take(600)
        )
        return if (imp.id.isBlank()) createDoc("implants", fields)
        else updateDoc("implants", imp.id, fields).map { imp.id }
    }

    suspend fun updateImplantStage(id: String, stage: String): Result<Unit> =
        updateDoc("implants", id, mapOf("stage" to stage))

    // --- Financials ---
    suspend fun saveFinancial(fin: FinancialRecord): Result<String> {
        if (fin.patientName.isBlank() || fin.treatmentSummary.isBlank()) {
            return Result.failure(IllegalArgumentException("نام بیمار و شرح تراکنش الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "patientId" to fin.patientId.ifBlank { "direct" }.take(128),
            "patientName" to fin.patientName.trim().take(120),
            "patientFileNumber" to fin.patientFileNumber.trim().take(40),
            "doctorName" to fin.doctorName.trim().take(120).ifBlank { "دکتر مهدی امیری" },
            "treatmentSummary" to fin.treatmentSummary.trim().take(200),
            "palmerTooth" to fin.palmerTooth.trim().take(30),
            "paymentType" to fin.paymentType,
            "totalAmount" to fin.totalAmount.coerceAtLeast(0L),
            "paidAmount" to fin.paidAmount.coerceAtLeast(0L),
            "dueDateJalali" to fin.dueDateJalali.trim().take(20),
            "chequeNumber" to fin.chequeNumber.trim().take(40),
            "chequeBank" to fin.chequeBank.trim().take(60),
            "sayadiId" to fin.sayadiId.trim().take(30),
            "installmentIndex" to fin.installmentIndex.coerceIn(0L, 60L),
            "installmentTotal" to fin.installmentTotal.coerceIn(0L, 60L),
            "status" to fin.status,
            "reminderDaysBefore" to fin.reminderDaysBefore.coerceIn(0L, 90L),
            "notes" to fin.notes.trim().take(600)
        )
        return if (fin.id.isBlank()) createDoc("financials", fields)
        else updateDoc("financials", fin.id, fields).map { fin.id }
    }

    suspend fun settleFinancial(id: String, totalAmount: Long): Result<Unit> =
        updateDoc("financials", id, mapOf("paidAmount" to totalAmount, "status" to "PAID"))

    // --- Inventory ---
    suspend fun saveInventoryItem(item: InventoryItem): Result<String> {
        if (item.name.isBlank()) return Result.failure(IllegalArgumentException("نام کالا الزامی است"))
        val fields = mapOf<String, Any?>(
            "name" to item.name.trim().take(140),
            "category" to item.category.trim().take(80).ifBlank { "مصرفی" },
            "brand" to item.brand.trim().take(80),
            "unit" to item.unit.trim().take(40).ifBlank { "عدد" },
            "quantity" to item.quantity.coerceAtLeast(0L),
            "minThreshold" to item.minThreshold.coerceAtLeast(0L),
            "unitPrice" to item.unitPrice.coerceAtLeast(0L),
            "expiryDateJalali" to item.expiryDateJalali.trim().take(20),
            "supplierName" to item.supplierName.trim().take(120)
        )
        return if (item.id.isBlank()) createDoc("inventory", fields)
        else updateDoc("inventory", item.id, fields).map { item.id }
    }

    suspend fun adjustInventoryQuantity(id: String, newQty: Long): Result<Unit> =
        updateDoc("inventory", id, mapOf("quantity" to newQty.coerceAtLeast(0L)))

    // --- Reminders ---
    suspend fun saveReminder(rem: ReminderItem): Result<String> {
        if (rem.title.isBlank()) return Result.failure(IllegalArgumentException("عنوان یادآوری الزامی است"))
        val fields = mapOf<String, Any?>(
            "title" to rem.title.trim().take(160),
            "description" to rem.description.trim().take(600),
            "category" to rem.category,
            "patientId" to rem.patientId.take(128),
            "patientName" to rem.patientName.trim().take(120),
            "targetDateJalali" to rem.targetDateJalali.trim().take(20),
            "daysBefore" to rem.daysBefore.coerceIn(0L, 180L),
            "priority" to rem.priority,
            "completed" to rem.completed
        )
        return if (rem.id.isBlank()) createDoc("reminders", fields)
        else updateDoc("reminders", rem.id, fields).map { rem.id }
    }

    suspend fun toggleReminder(id: String, completed: Boolean): Result<Unit> =
        updateDoc("reminders", id, mapOf("completed" to completed))

    // --- Messages & Ads ---
    suspend fun saveMessage(msg: MessageCampaign): Result<String> {
        if (msg.title.isBlank() || msg.body.isBlank()) {
            return Result.failure(IllegalArgumentException("عنوان و متن پیام الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "title" to msg.title.trim().take(140),
            "body" to msg.body.trim().take(1000),
            "channel" to msg.channel,
            "audienceType" to msg.audienceType,
            "recipientName" to msg.recipientName.trim().take(120),
            "recipientPhone" to msg.recipientPhone.trim().take(24),
            "scheduledDateJalali" to msg.scheduledDateJalali.trim().take(20),
            "status" to msg.status
        )
        return if (msg.id.isBlank()) createDoc("messages", fields)
        else updateDoc("messages", msg.id, fields).map { msg.id }
    }

    // --- Staff ---
    suspend fun saveStaff(member: StaffMember): Result<String> {
        if (member.fullName.isBlank() || member.email.length < 3 || member.phone.length < 4) {
            return Result.failure(IllegalArgumentException("نام، جیمیل و شماره موبایل پرسنل الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "fullName" to member.fullName.trim().take(120),
            "role" to member.role,
            "email" to member.email.trim().take(180),
            "phone" to member.phone.trim().take(24),
            "pinCode" to member.pinCode.trim().padEnd(4, '0').take(12),
            "compensationModel" to member.compensationModel,
            "commissionPercent" to member.commissionPercent.coerceIn(0L, 100L),
            "fixedFeeAmount" to member.fixedFeeAmount.coerceAtLeast(0L),
            "canEditPrices" to member.canEditPrices,
            "canDeleteRecords" to member.canDeleteRecords,
            "canViewFinancials" to member.canViewFinancials,
            "canManageStaff" to member.canManageStaff,
            "active" to member.active
        )
        return if (member.id.isBlank()) createDoc("staff", fields)
        else updateDoc("staff", member.id, fields).map { member.id }
    }

    // --- Services Catalog ---
    suspend fun saveServiceItem(srv: DentalServiceItem): Result<String> {
        if (srv.name.isBlank() || srv.category.isBlank()) {
            return Result.failure(IllegalArgumentException("دسته‌بندی و نام خدمت الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "category" to srv.category.trim().take(80),
            "name" to srv.name.trim().take(140),
            "defaultPrice" to srv.defaultPrice.coerceAtLeast(0L),
            "defaultLabCost" to srv.defaultLabCost.coerceAtLeast(0L),
            "defaultDurationMinutes" to srv.defaultDurationMinutes.coerceIn(5L, 480L),
            "active" to srv.active
        )
        return if (srv.id.isBlank()) createDoc("services", fields)
        else updateDoc("services", srv.id, fields).map { srv.id }
    }

    // --- Lab Directory ---
    suspend fun saveLabDirectory(lab: DentalLabDirectory): Result<String> {
        if (lab.name.isBlank() || lab.phone.length < 4) {
            return Result.failure(IllegalArgumentException("نام و تلفن لابراتوار الزامی است"))
        }
        val fields = mapOf<String, Any?>(
            "name" to lab.name.trim().take(120),
            "specialty" to lab.specialty,
            "phone" to lab.phone.trim().take(24),
            "contactPerson" to lab.contactPerson.trim().take(120),
            "address" to lab.address.trim().take(300),
            "avgTurnaroundDays" to lab.avgTurnaroundDays.coerceIn(1L, 90L)
        )
        return if (lab.id.isBlank()) createDoc("labs", fields)
        else updateDoc("labs", lab.id, fields).map { lab.id }
    }
}
