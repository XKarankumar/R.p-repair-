const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_rp_123";
const OTHER_UID = "attacker_456";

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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user cannot read or write any shop collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("bills").get());
  await assertFails(
    unauthDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      shopName: "Hack Shop",
      language: "en",
      smsLanguage: "hi",
      autoDraftSms: true,
      nextBillNumber: 1,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: another authenticated user cannot read or write owner data", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      shopName: "R.P Phone Repair",
      language: "en",
      smsLanguage: "hi",
      autoDraftSms: true,
      nextBillNumber: 1,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertFails(otherDb.collection("users").doc(OWNER_UID).get());
  await assertFails(otherDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_1").set({
      userId: OWNER_UID,
      name: "Rahul",
      phone: "9876543210",
      phoneNormalized: "9876543210",
      totalBilled: 70,
      totalPaid: 0,
      totalDue: 70,
      billsCount: 1,
      repairsCount: 0,
      deleted: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Shop profile create, partial update, and invalid field rejection", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const docRef = ownerDb.collection("users").doc(OWNER_UID);

  await assertSucceeds(
    docRef.set({
      userId: OWNER_UID,
      shopName: "R.P Phone Repair",
      shopTagline: "Smart Mobile Care",
      shopAddress: "Main Market",
      shopPhone: "9876500000",
      language: "en",
      smsLanguage: "hi",
      autoDraftSms: true,
      nextBillNumber: 1,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  await assertSucceeds(
    docRef.update({
      language: "hi",
      nextBillNumber: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    docRef.update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );
});

test("Customer create (without address), search list, soft delete & restore", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const customersCol = ownerDb.collection("users").doc(OWNER_UID).collection("customers");

  // Save customer even if address is unknown (omitted optional fields)
  await assertSucceeds(
    customersCol.doc("cust_1").set({
      userId: OWNER_UID,
      name: "Rahul",
      phone: "9876543210",
      phoneNormalized: "9876543210",
      totalBilled: 70,
      totalPaid: 0,
      totalDue: 70,
      billsCount: 1,
      repairsCount: 0,
      deleted: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  await assertSucceeds(customersCol.get());

  // Soft delete
  await assertSucceeds(
    customersCol.doc("cust_1").update({
      deleted: true,
      deletedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Hard delete must fail
  await assertFails(customersCol.doc("cust_1").delete());

  // Future timestamp must fail
  await assertFails(
    customersCol.doc("cust_2").set({
      userId: OWNER_UID,
      name: "Future",
      phone: "9876543211",
      phoneNormalized: "9876543211",
      totalBilled: 0,
      totalPaid: 0,
      totalDue: 0,
      billsCount: 0,
      repairsCount: 0,
      deleted: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Products and immutable StockMovement audit logs", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const productsCol = ownerDb.collection("users").doc(OWNER_UID).collection("products");
  const movementsCol = ownerDb.collection("users").doc(OWNER_UID).collection("stock_movements");

  await assertSucceeds(
    productsCol.doc("prod_1").set({
      userId: OWNER_UID,
      name: "Mobile Glass",
      category: "Mobile Glass",
      purchasePrice: 30,
      sellingPrice: 70,
      stockQuantity: 25,
      lowStockThreshold: 5,
      trackStock: true,
      deleted: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  await assertSucceeds(
    movementsCol.doc("mov_1").set({
      userId: OWNER_UID,
      productId: "prod_1",
      productName: "Mobile Glass",
      movementType: "SALE_DEDUCTION",
      quantityChange: -1,
      balanceAfter: 24,
      referenceBillId: "bill_1",
      createdAt: pastDate(3000),
    })
  );

  // Stock movements are immutable (no update or delete)
  await assertFails(movementsCol.doc("mov_1").update({ quantityChange: -5 }));
  await assertFails(movementsCol.doc("mov_1").delete());
});

test("Bills and immutable Payments enforce financial integrity", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const billsCol = ownerDb.collection("users").doc(OWNER_UID).collection("bills");
  const paymentsCol = ownerDb.collection("users").doc(OWNER_UID).collection("payments");

  await assertSucceeds(
    billsCol.doc("bill_1").set({
      userId: OWNER_UID,
      billNumber: "RP-2026-0001",
      customerId: "cust_1",
      customerName: "Rahul",
      customerPhone: "9876543210",
      items: [
        {
          productId: "prod_1",
          productName: "Mobile Glass",
          category: "Mobile Glass",
          quantity: 1,
          rate: 70,
          purchasePrice: 30,
          lineTotal: 70,
          trackStock: true,
        },
      ],
      subtotal: 70,
      discount: 0,
      totalAmount: 70,
      paidAmount: 0,
      remainingAmount: 70,
      paymentStatus: "UNPAID",
      clientRequestId: "req_bill_1",
      deleted: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Payment record creation
  await assertSucceeds(
    paymentsCol.doc("pay_1").set({
      userId: OWNER_UID,
      billId: "bill_1",
      billNumber: "RP-2026-0001",
      customerId: "cust_1",
      customerName: "Rahul",
      customerPhone: "9876543210",
      amount: 20,
      paymentMethod: "CASH",
      previousDue: 70,
      remainingAfter: 50,
      clientRequestId: "req_pay_1",
      deleted: false,
      createdAt: pastDate(2000),
    })
  );

  // Update bill payment status
  await assertSucceeds(
    billsCol.doc("bill_1").update({
      paidAmount: 20,
      remainingAmount: 50,
      paymentStatus: "PARTIAL_PAID",
      updatedAt: pastDate(1000),
    })
  );

  // Reject modifying payment amount or hard-deleting bills/payments
  await assertFails(paymentsCol.doc("pay_1").update({ amount: 999 }));
  await assertFails(paymentsCol.doc("pay_1").delete());
  await assertFails(billsCol.doc("bill_1").delete());

  // Reject `@DocumentId` 'id' field in payload
  await assertFails(
    billsCol.doc("bill_2").set({
      id: "bill_2",
      userId: OWNER_UID,
      billNumber: "RP-2026-0002",
      customerId: "cust_1",
      customerName: "Rahul",
      customerPhone: "9876543210",
      items: [{ productName: "Cover", quantity: 1, rate: 100, lineTotal: 100 }],
      subtotal: 100,
      discount: 0,
      totalAmount: 100,
      paidAmount: 100,
      remainingAmount: 0,
      paymentStatus: "FULLY_PAID",
      clientRequestId: "req_bill_2",
      deleted: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Repairs, SMS logs, and Employees rules validation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const base = ownerDb.collection("users").doc(OWNER_UID);

  await assertSucceeds(
    base.collection("repairs").doc("rep_1").set({
      userId: OWNER_UID,
      jobNumber: "JOB-1001",
      customerId: "cust_1",
      customerName: "Rahul",
      customerPhone: "9876543210",
      phoneBrand: "Samsung",
      phoneModel: "Galaxy A15",
      problemDescription: "Broken display folder",
      repairService: "Display",
      estimatedCost: 1500,
      advancePayment: 500,
      remainingPayment: 1000,
      repairStatus: "RECEIVED",
      deleted: false,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  await assertSucceeds(
    base.collection("repairs").doc("rep_1").update({
      repairStatus: "READY",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    base.collection("sms_logs").doc("sms_1").set({
      userId: OWNER_UID,
      customerId: "cust_1",
      customerName: "Rahul",
      customerPhone: "9876543210",
      billId: "bill_1",
      billNumber: "RP-2026-0001",
      smsType: "NEW_UDHAAR",
      language: "hi",
      messageBody: "Namaste Rahul ji! R.P Phone Repair par aapka Mobile Glass ka bill Rs 70 bana hai.",
      channel: "SMS_APP",
      deliveryStatus: "HANDED_TO_SMS_APP",
      statusNote: "Opened in Android SMS app",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    base.collection("employees").doc("emp_1").set({
      userId: OWNER_UID,
      name: "Aman",
      phone: "9876511111",
      role: "TECHNICIAN",
      active: true,
      canCreateBills: true,
      canRecordPayments: true,
      canManageInventory: false,
      canViewFinancialReports: false,
      canSoftDelete: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
});
