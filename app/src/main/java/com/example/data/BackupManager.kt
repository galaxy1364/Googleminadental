package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.*
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    fun buildBackupJson(
        patients: List<Patient>,
        appointments: List<Appointment>,
        treatments: List<TreatmentRecord>,
        labOrders: List<LabOrder>,
        implants: List<ImplantCase>,
        financials: List<FinancialRecord>,
        inventory: List<InventoryItem>,
        reminders: List<ReminderItem>,
        services: List<DentalServiceItem>,
        labs: List<DentalLabDirectory>
    ): String {
        val root = JSONObject()
        root.put("app", "MinaDental")
        root.put("version", 1)
        root.put("exportedJalali", JalaliCalendar.todayFullLabel())

        root.put("patients", JSONArray().apply {
            patients.forEach { p ->
                put(JSONObject().apply {
                    put("fileNumber", p.fileNumber)
                    put("fullName", p.fullName)
                    put("phone", p.phone)
                    put("nationalId", p.nationalId)
                    put("birthDateJalali", p.birthDateJalali)
                    put("gender", p.gender)
                    put("bloodType", p.bloodType)
                    put("allergies", p.allergies)
                    put("medicalNotes", p.medicalNotes)
                    put("assignedDoctorName", p.assignedDoctorName)
                    put("activeStage", p.activeStage)
                    put("totalBilled", p.totalBilled)
                    put("totalPaid", p.totalPaid)
                    val chartObj = JSONObject()
                    p.palmerChart.forEach { (k, v) -> chartObj.put(k, v) }
                    put("palmerChart", chartObj)
                })
            }
        })

        root.put("appointments", JSONArray().apply {
            appointments.forEach { a ->
                put(JSONObject().apply {
                    put("patientId", a.patientId)
                    put("patientName", a.patientName)
                    put("patientPhone", a.patientPhone)
                    put("doctorName", a.doctorName)
                    put("jalaliDate", a.jalaliDate)
                    put("timeSlot", a.timeSlot)
                    put("durationMinutes", a.durationMinutes)
                    put("serviceTitle", a.serviceTitle)
                    put("status", a.status)
                    put("notes", a.notes)
                    put("reminderDaysBefore", a.reminderDaysBefore)
                })
            }
        })

        root.put("treatments", JSONArray().apply {
            treatments.forEach { t ->
                put(JSONObject().apply {
                    put("patientId", t.patientId)
                    put("patientName", t.patientName)
                    put("patientFileNumber", t.patientFileNumber)
                    put("doctorName", t.doctorName)
                    put("palmerQuadrant", t.palmerQuadrant)
                    put("toothNumber", t.toothNumber)
                    put("serviceCategory", t.serviceCategory)
                    put("serviceName", t.serviceName)
                    put("basePrice", t.basePrice)
                    put("discount", t.discount)
                    put("finalPrice", t.finalPrice)
                    put("labCost", t.labCost)
                    put("jalaliDate", t.jalaliDate)
                    put("stage", t.stage)
                    put("notes", t.notes)
                    put("priceLocked", t.priceLocked)
                    put("createdByRole", t.createdByRole)
                })
            }
        })

        root.put("labOrders", JSONArray().apply {
            labOrders.forEach { l ->
                put(JSONObject().apply {
                    put("patientId", l.patientId)
                    put("patientName", l.patientName)
                    put("patientFileNumber", l.patientFileNumber)
                    put("doctorName", l.doctorName)
                    put("labName", l.labName)
                    put("labType", l.labType)
                    put("prosthesisType", l.prosthesisType)
                    put("palmerTooth", l.palmerTooth)
                    put("shade", l.shade)
                    put("sendDateJalali", l.sendDateJalali)
                    put("dueDateJalali", l.dueDateJalali)
                    put("receiveDateJalali", l.receiveDateJalali)
                    put("cost", l.cost)
                    put("stage", l.stage)
                    put("reminderDaysBefore", l.reminderDaysBefore)
                    put("notes", l.notes)
                })
            }
        })

        root.put("implants", JSONArray().apply {
            implants.forEach { i ->
                put(JSONObject().apply {
                    put("patientId", i.patientId)
                    put("patientName", i.patientName)
                    put("patientFileNumber", i.patientFileNumber)
                    put("doctorName", i.doctorName)
                    put("palmerTooth", i.palmerTooth)
                    put("brandSystem", i.brandSystem)
                    put("fixtureSize", i.fixtureSize)
                    put("surgeryDateJalali", i.surgeryDateJalali)
                    put("healingDateJalali", i.healingDateJalali)
                    put("impressionDateJalali", i.impressionDateJalali)
                    put("labOrderDateJalali", i.labOrderDateJalali)
                    put("deliveryDateJalali", i.deliveryDateJalali)
                    put("stage", i.stage)
                    put("reminderDaysBefore", i.reminderDaysBefore)
                    put("totalCost", i.totalCost)
                    put("notes", i.notes)
                })
            }
        })

        root.put("financials", JSONArray().apply {
            financials.forEach { f ->
                put(JSONObject().apply {
                    put("patientId", f.patientId)
                    put("patientName", f.patientName)
                    put("patientFileNumber", f.patientFileNumber)
                    put("doctorName", f.doctorName)
                    put("treatmentSummary", f.treatmentSummary)
                    put("palmerTooth", f.palmerTooth)
                    put("paymentType", f.paymentType)
                    put("totalAmount", f.totalAmount)
                    put("paidAmount", f.paidAmount)
                    put("dueDateJalali", f.dueDateJalali)
                    put("chequeNumber", f.chequeNumber)
                    put("chequeBank", f.chequeBank)
                    put("sayadiId", f.sayadiId)
                    put("installmentIndex", f.installmentIndex)
                    put("installmentTotal", f.installmentTotal)
                    put("status", f.status)
                    put("reminderDaysBefore", f.reminderDaysBefore)
                    put("notes", f.notes)
                })
            }
        })

        root.put("inventory", JSONArray().apply {
            inventory.forEach { inv ->
                put(JSONObject().apply {
                    put("name", inv.name)
                    put("category", inv.category)
                    put("brand", inv.brand)
                    put("unit", inv.unit)
                    put("quantity", inv.quantity)
                    put("minThreshold", inv.minThreshold)
                    put("unitPrice", inv.unitPrice)
                    put("expiryDateJalali", inv.expiryDateJalali)
                    put("supplierName", inv.supplierName)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            reminders.forEach { r ->
                put(JSONObject().apply {
                    put("title", r.title)
                    put("description", r.description)
                    put("category", r.category)
                    put("patientId", r.patientId)
                    put("patientName", r.patientName)
                    put("targetDateJalali", r.targetDateJalali)
                    put("daysBefore", r.daysBefore)
                    put("priority", r.priority)
                    put("completed", r.completed)
                })
            }
        })

        root.put("services", JSONArray().apply {
            services.forEach { s ->
                put(JSONObject().apply {
                    put("category", s.category)
                    put("name", s.name)
                    put("defaultPrice", s.defaultPrice)
                    put("defaultLabCost", s.defaultLabCost)
                    put("defaultDurationMinutes", s.defaultDurationMinutes)
                    put("active", s.active)
                })
            }
        })

        root.put("labs", JSONArray().apply {
            labs.forEach { l ->
                put(JSONObject().apply {
                    put("name", l.name)
                    put("specialty", l.specialty)
                    put("phone", l.phone)
                    put("contactPerson", l.contactPerson)
                    put("address", l.address)
                    put("avgTurnaroundDays", l.avgTurnaroundDays)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun writeToUri(context: Context, uri: Uri, json: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: return@withContext Result.failure(IllegalStateException("دسترسی به فایل خروجی میسر نشد"))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: return@withContext Result.failure(IllegalStateException("فایل بک‌آپ قابل خواندن نیست"))
                Result.success(text)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
