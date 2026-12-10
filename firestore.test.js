const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: cannot read or write any workspace collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("employees").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notices").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("attendance").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set({
      userId: ALICE_UID,
      employeeCode: "EMP01",
      name: "Riya Das",
      pin: "123456",
      roleTitle: "Lead",
      department: "Ops",
      status: "ACTIVE",
      checkedIn: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's workspace data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set({
      userId: ALICE_UID,
      employeeCode: "EMP02",
      name: "Arjun Roy",
      pin: "654321",
      roleTitle: "Associate",
      department: "Front Desk",
      status: "ACTIVE",
      checkedIn: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("employees").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").delete());
});

test("Owner employee CRUD: valid create, partial updates, and validation rejections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create with new active, selfie, and location fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set({
      userId: ALICE_UID,
      employeeCode: "EMP01",
      name: "Nakul Sen",
      pin: "112233",
      roleTitle: "Supervisor",
      department: "Floor",
      status: "ACTIVE",
      isActive: true,
      checkedIn: false,
      profileSelfieUrl: null,
      isLocationSharingActive: false,
      latitude: null,
      longitude: null,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin observeEmployees()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );

  // Partial profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      employeeCode: "EMP01",
      name: "Nakul S.",
      pin: "445566",
      roleTitle: "Manager",
      department: "Operations",
      status: "ON_LEAVE",
      isActive: false,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Partial selfie update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      profileSelfieUrl: "data:image/jpeg;base64,abc123",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Partial live location sharing update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      isLocationSharingActive: true,
      latitude: 22.5726,
      longitude: 88.3639,
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Reject out-of-range coordinates
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      isLocationSharingActive: true,
      latitude: 120.0,
      longitude: 88.3639,
      updatedAt: new Date(Date.now() - 1100),
    })
  );

  // Partial check-in update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      checkedIn: true,
      isActive: true,
      lastCheckInAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial check-out update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      checkedIn: false,
      isActive: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_2").set({
      id: "emp_2",
      userId: ALICE_UID,
      employeeCode: "EMP02",
      name: "Extra Id",
      pin: "123456",
      roleTitle: "Staff",
      department: "Ops",
      status: "ACTIVE",
      checkedIn: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid PIN (not 6 digits)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_3").set({
      userId: ALICE_UID,
      employeeCode: "EMP03",
      name: "Bad Pin",
      pin: "1234",
      roleTitle: "Staff",
      department: "Ops",
      status: "ACTIVE",
      checkedIn: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_4").set({
      userId: ALICE_UID,
      employeeCode: "EMP04",
      name: "Future Emp",
      pin: "998877",
      roleTitle: "Staff",
      department: "Ops",
      status: "ACTIVE",
      checkedIn: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner tasks, notices, and immutable attendance logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Task create & status update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Morning Inventory Check",
      description: "Verify aisle 3 stock levels.",
      assignedEmployeeId: "emp_1",
      assignedEmployeeName: "Nakul Sen",
      priority: "HIGH",
      status: "OPEN",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Notice create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notices").doc("notice_1").set({
      userId: ALICE_UID,
      title: "Store Hours Updated",
      message: "Open 9 AM to 9 PM all week.",
      audience: "ALL",
      pinned: true,
      authorLabel: "Admin",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notices").doc("notice_1").update({
      title: "Updated Hours",
      message: "Open 8:30 AM to 9:30 PM.",
      audience: "GUESTS",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Attendance log create & immutable update rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("log_1").set({
      userId: ALICE_UID,
      employeeId: "emp_1",
      employeeName: "Nakul Sen",
      action: "CHECK_IN",
      note: "Morning shift",
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("log_1").update({
      action: "CHECK_OUT",
    })
  );
});
