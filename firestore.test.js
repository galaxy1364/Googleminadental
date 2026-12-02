const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CLINIC_UID = "doctor_mehdi_123";
const OTHER_UID = "other_clinic_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write clinic patients", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    unauthDb.collection("users").doc(CLINIC_UID).collection("patients").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_1")
      .set({
        userId: CLINIC_UID,
        fileNumber: "MD-1405-001",
        fullName: "علی رضایی",
        phone: "09121234567",
        gender: "MALE",
        activeStage: "INTAKE",
        totalBilled: 0,
        totalPaid: 0,
        palmerChart: {},
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Authenticated clinic owner can CRUD patients, treatments, labs, implants, financials, inventory, reminders, staff, and services", async () => {
  const db = testEnv.authenticatedContext(CLINIC_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const root = db.collection("users").doc(CLINIC_UID);

  // Clinic profile
  await assertSucceeds(
    root.set({
      userId: CLINIC_UID,
      clinicName: "کلینیک مینادنتال",
      managerName: "دکتر مهدی امیری",
      managerEmail: "mehdi.amiri19851364@gmail.com",
      backupSchedule: "REALTIME",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Patient create + partial update + list
  await assertSucceeds(
    root.collection("patients").doc("pat_1").set({
      userId: CLINIC_UID,
      fileNumber: "MD-1405-101",
      fullName: "سارا محمدی",
      phone: "09120001122",
      gender: "FEMALE",
      assignedDoctorName: "دکتر مهدی امیری",
      activeStage: "TREATMENT",
      totalBilled: 12000000,
      totalPaid: 5000000,
      palmerChart: { UR_6: "درمان ریشه" },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    root.collection("patients").doc("pat_1").update({
      activeStage: "LAB",
      palmerChart: { UR_6: "روکش زیرکونیا" },
      updatedAt: updated,
    })
  );
  await assertSucceeds(root.collection("patients").get());

  // Treatment record (Palmer notation + priceLocked)
  await assertSucceeds(
    root.collection("treatments").doc("tr_1").set({
      userId: CLINIC_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      patientFileNumber: "MD-1405-101",
      doctorName: "دکتر مهدی امیری",
      palmerQuadrant: "UR",
      toothNumber: 6,
      serviceCategory: "درمان ریشه",
      serviceName: "عصب‌کشی مولر",
      basePrice: 6500000,
      discount: 500000,
      finalPrice: 6000000,
      labCost: 1500000,
      jalaliDate: "1405/09/10",
      stage: "IN_PROGRESS",
      priceLocked: true,
      createdByRole: "MANAGER",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Lab order
  await assertSucceeds(
    root.collection("labOrders").doc("lab_1").set({
      userId: CLINIC_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      doctorName: "دکتر مهدی امیری",
      labName: "لابراتوار پارس دنت",
      labType: "FIXED",
      prosthesisType: "روکش زیرکونیا",
      palmerTooth: "UR-6",
      shade: "A2",
      sendDateJalali: "1405/09/10",
      dueDateJalali: "1405/09/16",
      cost: 2200000,
      stage: "SENT",
      reminderDaysBefore: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Implant case
  await assertSucceeds(
    root.collection("implants").doc("imp_1").set({
      userId: CLINIC_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      doctorName: "دکتر مهدی امیری",
      palmerTooth: "LL-6",
      brandSystem: "Straumann",
      fixtureSize: "4.1x10mm",
      surgeryDateJalali: "1405/09/10",
      healingDateJalali: "1405/12/10",
      stage: "SURGERY",
      reminderDaysBefore: 3,
      totalCost: 24000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Financial cheque/installment
  await assertSucceeds(
    root.collection("financials").doc("fin_1").set({
      userId: CLINIC_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      doctorName: "دکتر مهدی امیری",
      treatmentSummary: "ایمپلنت دندان ۶ پایین چپ",
      palmerTooth: "LL-6",
      paymentType: "CHEQUE",
      totalAmount: 12000000,
      paidAmount: 0,
      dueDateJalali: "1405/10/01",
      chequeNumber: "458912",
      chequeBank: "ملت",
      sayadiId: "1234567890123456",
      installmentIndex: 1,
      installmentTotal: 2,
      status: "PENDING",
      reminderDaysBefore: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Inventory & Reminder & Staff & Service
  await assertSucceeds(
    root.collection("inventory").doc("inv_1").set({
      userId: CLINIC_UID,
      name: "کامپوزیت A2",
      category: "ترمیمی",
      unit: "سرنگ",
      quantity: 3,
      minThreshold: 5,
      unitPrice: 1850000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    root.collection("reminders").doc("rem_1").set({
      userId: CLINIC_UID,
      title: "سررسید چک صیادی سارا محمدی",
      category: "CHEQUE",
      patientId: "pat_1",
      patientName: "سارا محمدی",
      targetDateJalali: "1405/10/01",
      daysBefore: 3,
      priority: "HIGH",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    root.collection("staff").doc("st_1").set({
      userId: CLINIC_UID,
      fullName: "دکتر مهدی امیری",
      role: "MANAGER",
      email: "mehdi.amiri19851364@gmail.com",
      phone: "09121112233",
      pinCode: "1364",
      compensationModel: "PERCENTAGE",
      commissionPercent: 100,
      fixedFeeAmount: 0,
      canEditPrices: true,
      canDeleteRecords: true,
      canViewFinancials: true,
      canManageStaff: true,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    root.collection("services").doc("srv_1").set({
      userId: CLINIC_UID,
      category: "ایمپلنت",
      name: "ایمپلنت کره‌ای کامل",
      defaultPrice: 18000000,
      defaultLabCost: 4000000,
      defaultDurationMinutes: 60,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation, ghost fields, immutable createdAt, and future timestamps are rejected", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_1")
      .set({
        userId: CLINIC_UID,
        fileNumber: "MD-1",
        fullName: "مریم کریمی",
        phone: "09123334455",
        gender: "FEMALE",
        activeStage: "INTAKE",
        totalBilled: 0,
        totalPaid: 0,
        palmerChart: {},
        createdAt: created,
        updatedAt: created,
      });
  });

  // Cross-user read & write denied
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("users").doc(CLINIC_UID).collection("patients").get()
  );
  await assertFails(
    otherDb
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_1")
      .get()
  );

  // Ghost field & @DocumentId 'id' & future timestamp & createdAt mutation denied
  const ownerDb = testEnv.authenticatedContext(CLINIC_UID).firestore();
  await assertFails(
    ownerDb
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_2")
      .set({
        id: "pat_2",
        userId: CLINIC_UID,
        fileNumber: "MD-2",
        fullName: "حسین",
        phone: "09120000000",
        gender: "MALE",
        activeStage: "INTAKE",
        totalBilled: 0,
        totalPaid: 0,
        palmerChart: {},
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    ownerDb
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_1")
      .update({
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    ownerDb
      .collection("users")
      .doc(CLINIC_UID)
      .collection("patients")
      .doc("pat_3")
      .set({
        userId: CLINIC_UID,
        fileNumber: "MD-3",
        fullName: "تست آینده",
        phone: "09120000000",
        gender: "MALE",
        activeStage: "INTAKE",
        totalBilled: 0,
        totalPaid: 0,
        palmerChart: {},
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});
