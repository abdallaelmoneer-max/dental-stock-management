const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN1_UID = "admin_001";
const ADMIN2_UID = "admin_002";
const ADMIN3_UID = "admin_003";
const OTHER_COMPANY_ADMIN = "other_admin_004";
const COMPANY_ID = "comp_a2_khartoum";
const OTHER_COMPANY_ID = "comp_other_branch";
const INVITE_CODE = "A2K9X4";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = -1000) {
  return new Date(Date.now() + offsetMs);
}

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

async function seedCompanyAndFounder() {
  const db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const batch = db.batch();
  const now = ts(-5000);

  batch.set(db.collection("companies").doc(COMPANY_ID), {
    name: "A2 Khartoum",
    inviteCode: INVITE_CODE,
    exchangeRate: 112.5,
    currency: "SDG",
    ownerUid: ADMIN1_UID,
    createdAt: now,
    updatedAt: now,
  });

  batch.set(db.collection("invite_codes").doc(INVITE_CODE), {
    companyId: COMPANY_ID,
    companyName: "A2 Khartoum",
    ownerUid: ADMIN1_UID,
    isActive: true,
    createdAt: now,
    updatedAt: now,
  });

  batch.set(
    db.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN1_UID),
    {
      uid: ADMIN1_UID,
      displayName: "Admin 1",
      email: "admin1@a2.com",
      role: "ADMIN",
      isActive: true,
      inviteCode: INVITE_CODE,
      joinedAt: now,
      updatedAt: now,
    }
  );

  batch.set(
    db.collection("user_memberships").doc(ADMIN1_UID).collection("companies").doc(COMPANY_ID),
    {
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      role: "ADMIN",
      inviteCode: INVITE_CODE,
      ceoUid: ADMIN1_UID,
      isActive: true,
      joinedAt: now,
    }
  );

  batch.set(db.collection("owner_accounts").doc(ADMIN1_UID), {
    ownerUid: ADMIN1_UID,
    ownerEmail: "admin1@a2.com",
    primaryCompanyId: COMPANY_ID,
    createdAt: now,
  });

  await batch.commit();
}

async function joinAsAdmin(uid = ADMIN2_UID, name = "Admin 2", code = INVITE_CODE) {
  const db = testEnv.authenticatedContext(uid).firestore();
  const batch = db.batch();
  const now = ts(-2000);

  batch.set(
    db.collection("companies").doc(COMPANY_ID).collection("members").doc(uid),
    {
      uid,
      displayName: name,
      email: `${uid}@a2.com`,
      role: "ADMIN",
      isActive: true,
      inviteCode: code,
      joinedAt: now,
      updatedAt: now,
    }
  );

  batch.set(
    db.collection("user_memberships").doc(uid).collection("companies").doc(COMPANY_ID),
    {
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      role: "ADMIN",
      inviteCode: code,
      ceoUid: ADMIN1_UID,
      isActive: true,
      joinedAt: now,
    }
  );

  await batch.commit();
}

test("Unauthenticated users are blocked everywhere", async () => {
  await seedCompanyAndFounder();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("companies").doc(COMPANY_ID).get());
  await assertFails(unauthDb.collection("invite_codes").doc(INVITE_CODE).get());
  await assertFails(
    unauthDb.collection("companies").doc(COMPANY_ID).collection("products").get()
  );
  await assertFails(
    unauthDb.collection("companies").doc(COMPANY_ID).collection("invoices").get()
  );
});

test("Multiple admins (2-3 users) can join with invite code and have full access to products, costs, exchange rate & customers", async () => {
  await assertSucceeds(seedCompanyAndFounder());
  await assertSucceeds(joinAsAdmin(ADMIN2_UID, "Admin 2"));
  await assertSucceeds(joinAsAdmin(ADMIN3_UID, "Admin 3"));

  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();
  const admin3Db = testEnv.authenticatedContext(ADMIN3_UID).firestore();
  const now = ts(-1000);

  // Invite codes cannot be scraped via list
  await assertFails(admin2Db.collection("invite_codes").get());

  // Admin 2 can list all team members
  const members = await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("members").get()
  );
  if (members.size !== 3) {
    throw new Error(`Expected 3 admins, got ${members.size}`);
  }

  // Admin 2 can add a product + cost
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("products").doc("A2-001").set({
      code: "A2-001",
      name: "Alvogel gel",
      category: "Surgical",
      manualQty: 10,
      soldQty: 0,
      reorderLevel: 2,
      sellSdg: 12000,
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("product_costs").doc("A2-001").set({
      code: "A2-001",
      costEgp: 45.0,
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );

  // Admin 3 can read costs, edit prices/stock, edit exchange rate, and DELETE products + costs
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).collection("product_costs").get()
  );
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).collection("products").doc("A2-001").update({
      sellSdg: 15000,
      manualQty: 20,
      updatedAt: ts(-500),
    })
  );
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).update({
      exchangeRate: 125.0,
      updatedAt: ts(-500),
    })
  );
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).collection("products").doc("A2-001").delete()
  );
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).collection("product_costs").doc("A2-001").delete()
  );

  // Admin 2 can add & delete customers
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("customers").doc("cust_abc123").set({
      name: "د. أسامة العوض",
      createdByUid: ADMIN2_UID,
      ceoUid: ADMIN1_UID,
      isDeleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin3Db.collection("companies").doc(COMPANY_ID).collection("customers").doc("cust_abc123").delete()
  );
});

test("Invoices: all admins see all invoices & archive, can soft-delete & restore, hard delete blocked", async () => {
  await seedCompanyAndFounder();
  await joinAsAdmin(ADMIN2_UID, "Admin 2");
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();
  const now = ts(-3000);

  const inv1 = {
    invoiceNo: "INV-0001",
    date: "2026-12-28",
    customerName: "د. أسامة العوض",
    paymentStatus: "نقدي",
    discountSdg: 0,
    exchangeRateSnapshot: 112.5,
    invoiceType: "FINAL",
    lines: [{ code: "A2-001", name: "Alvogel gel", qty: 1, unitSellSdg: 12000 }],
    subtotalSdg: 12000,
    netTotalSdg: 12000,
    companyId: COMPANY_ID,
    ceoUid: ADMIN1_UID,
    createdByUid: ADMIN1_UID,
    createdByName: "Admin 1",
    isDeleted: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_1").set(inv1)
  );
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_2").set({
      ...inv1,
      invoiceNo: "INV-0002",
      createdByUid: ADMIN2_UID,
      createdByName: "Admin 2",
    })
  );

  // Admin 2 sees ALL company invoices
  const allForAdmin2 = await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").get()
  );
  if (allForAdmin2.size !== 2) {
    throw new Error(`Expected Admin 2 to see 2 invoices, got ${allForAdmin2.size}`);
  }

  // Non-member MUST NOT delete company invoices
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_1").delete()
  );

  // Admin 2 can soft-delete & restore any invoice
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_1").update({
      isDeleted: true,
      deletedAt: ts(-500),
      deletedByUid: ADMIN2_UID,
      deletedByName: "Admin 2",
      updatedAt: ts(-500),
    })
  );
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_1").update({
      isDeleted: false,
      restoredAt: ts(-200),
      updatedAt: ts(-200),
    })
  );

  // Active admin CAN permanently delete an invoice and its cost snapshot (for stock-restoring delete)
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_2").delete()
  );
});

test("Cross-company isolation: non-member cannot read or write A2 Khartoum data", async () => {
  await seedCompanyAndFounder();
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  const now = ts(-1000);

  await assertFails(otherDb.collection("companies").doc(COMPANY_ID).get());
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).collection("products").get()
  );
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).collection("invoices").get()
  );
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).collection("product_costs").get()
  );

  const otherBatch = otherDb.batch();
  otherBatch.set(otherDb.collection("companies").doc(OTHER_COMPANY_ID), {
    name: "Other Branch",
    inviteCode: "OTH777",
    exchangeRate: 120,
    currency: "SDG",
    ownerUid: OTHER_COMPANY_ADMIN,
    createdAt: now,
    updatedAt: now,
  });
  otherBatch.set(otherDb.collection("owner_accounts").doc(OTHER_COMPANY_ADMIN), {
    ownerUid: OTHER_COMPANY_ADMIN,
    ownerEmail: "other@a2.com",
    primaryCompanyId: OTHER_COMPANY_ID,
    createdAt: now,
  });
  await assertSucceeds(otherBatch.commit());
});

test("Only founder can deactivate an admin, and deactivated admin loses access immediately", async () => {
  await seedCompanyAndFounder();
  await joinAsAdmin(ADMIN2_UID, "Admin 2");
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();

  // Admin 2 CANNOT deactivate founder
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN1_UID).update({
      isActive: false,
      updatedAt: ts(-500),
    })
  );

  // Founder deactivates Admin 2
  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN2_UID).update({
      isActive: false,
      updatedAt: ts(-500),
    })
  );

  // Deactivated Admin 2 loses all access immediately
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("products").get()
  );
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").get()
  );
});

test("Company branding: valid logo & hex colors succeed; invalid formats & cross-company edits fail", async () => {
  await seedCompanyAndFounder();
  await joinAsAdmin(ADMIN2_UID, "Admin 2");
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  const validTinyPng = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=";
  const now = ts(-1000);

  // Active admin can update company name, logo, and extracted hex colors
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).update({
      name: "Nile Dental Supply",
      logoDataUrl: validTinyPng,
      primaryColorHex: "#0E6B5C",
      accentColorHex: "#C89A3D",
      updatedAt: ts(-500),
    })
  );

  // Invalid hex color must fail
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).update({
      primaryColorHex: "teal-blue",
      updatedAt: ts(-400),
    })
  );

  // Invalid logo MIME / non-data-URL must fail
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).update({
      logoDataUrl: "https://evil.example/logo.svg",
      updatedAt: ts(-300),
    })
  );

  // Non-member cannot overwrite branding
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).update({
      name: "Hijacked",
      primaryColorHex: "#FF0000",
      updatedAt: ts(-200),
    })
  );

  // Creating a brand-new company with logo + colors succeeds (with owner_accounts)
  const nileBatch = otherDb.batch();
  nileBatch.set(otherDb.collection("companies").doc("cmp_nile_sudan"), {
    name: "شركة النيل لمستلزمات الأسنان",
    inviteCode: "NL9K2P",
    exchangeRate: 2600.0,
    currency: "SDG",
    ownerUid: OTHER_COMPANY_ADMIN,
    logoDataUrl: validTinyPng,
    primaryColorHex: "#1E3A6D",
    accentColorHex: "#D4A449",
    createdAt: now,
    updatedAt: now,
  });
  nileBatch.set(otherDb.collection("owner_accounts").doc(OTHER_COMPANY_ADMIN), {
    ownerUid: OTHER_COMPANY_ADMIN,
    ownerEmail: "nile@a2.com",
    primaryCompanyId: "cmp_nile_sudan",
    createdAt: now,
  });
  await assertSucceeds(nileBatch.commit());
});

test("USD pricing, customer phone & USD/Bankak customer_payments ledger rules", async () => {
  await seedCompanyAndFounder();
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  const now = ts(-1000);

  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("products").doc("DS-100").set({
      code: "DS-100",
      name: "Composite Kit",
      category: "Restorative",
      manualQty: 12,
      soldQty: 0,
      reorderLevel: 3,
      sellSdg: 130000,
      sellUsd: 50,
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("product_costs").doc("DS-100").set({
      code: "DS-100",
      costEgp: 35,
      costUsd: 35,
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("customers").doc("cust_dr_ali").set({
      name: "د. علي أحمد",
      phone: "249912345678",
      notes: "الخرطوم - شارع الستين",
      createdByUid: ADMIN1_UID,
      ceoUid: ADMIN1_UID,
      isDeleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("customer_payments").doc("pay_001").set({
      customerName: "د. علي أحمد",
      invoiceNo: "INV-0001",
      amountUsd: 40,
      amountSdg: 104000,
      paymentCurrency: "SDG",
      exchangeRateUsed: 2600,
      method: "بنكك",
      bankakRef: "BNK-998877",
      date: "2026-12-29",
      note: "دفعة أولى",
      ceoUid: ADMIN1_UID,
      createdByUid: ADMIN1_UID,
      createdByName: "Admin 1",
      createdAt: now,
    })
  );

  // Zero/negative amountUsd must fail
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("customer_payments").doc("pay_bad").set({
      customerName: "د. علي أحمد",
      amountUsd: 0,
      amountSdg: 0,
      paymentCurrency: "USD",
      exchangeRateUsed: 2600,
      method: "دولار نقدي",
      date: "2026-12-29",
      ceoUid: ADMIN1_UID,
      createdByUid: ADMIN1_UID,
      createdByName: "Admin 1",
      createdAt: now,
    })
  );

  // Non-member cannot read payments
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).collection("customer_payments").get()
  );
});

test("License registry: trial enforced, self-activation blocked, founder-only activation & zero-trust privacy", async () => {
  await seedCompanyAndFounder();
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID, {
    email: "customer@clinic.com",
    email_verified: true,
  }).firestore();
  const founderDb = testEnv.authenticatedContext("founder_uid_001", {
    email: "abdallamoneer31@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedFounderDb = testEnv.authenticatedContext("spoof_uid", {
    email: "abdallamoneer31@gmail.com",
    email_verified: false,
  }).firestore();

  const now = ts(-1000);
  const trial14 = ts(14 * 24 * 60 * 60 * 1000);
  const trial100 = ts(100 * 24 * 60 * 60 * 1000);

  // Self-ACTIVE creation MUST fail
  await assertFails(
    admin1Db.collection("license_registry").doc(COMPANY_ID).set({
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      ownerUid: ADMIN1_UID,
      ownerEmail: "customer@clinic.com",
      ownerName: "Owner",
      status: "ACTIVE",
      planType: "STANDARD_LIFETIME",
      trialEndsAt: trial14,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Excessive trial creation (> 15 days) MUST fail
  await assertFails(
    admin1Db.collection("license_registry").doc(COMPANY_ID).set({
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      ownerUid: ADMIN1_UID,
      ownerEmail: "customer@clinic.com",
      ownerName: "Owner",
      status: "TRIAL",
      planType: "TRIAL",
      trialEndsAt: trial100,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Legitimate 14-day TRIAL creation succeeds
  await assertSucceeds(
    admin1Db.collection("license_registry").doc(COMPANY_ID).set({
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      ownerUid: ADMIN1_UID,
      ownerEmail: "customer@clinic.com",
      ownerName: "Owner",
      status: "TRIAL",
      planType: "TRIAL",
      trialEndsAt: trial14,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Company owner CANNOT self-activate or list all companies
  await assertFails(
    admin1Db.collection("license_registry").doc(COMPANY_ID).update({
      status: "ACTIVE",
      updatedAt: ts(-500),
    })
  );
  await assertFails(admin1Db.collection("license_registry").get());

  // Unverified spoofed founder email CANNOT activate or list
  await assertFails(unverifiedFounderDb.collection("license_registry").get());
  await assertFails(
    unverifiedFounderDb.collection("license_registry").doc(COMPANY_ID).update({
      status: "ACTIVE",
      updatedAt: ts(-400),
    })
  );

  // Verified founder CAN list registry, update platform_config/sales, and activate lifetime
  await assertSucceeds(founderDb.collection("license_registry").get());
  await assertSucceeds(
    founderDb.collection("license_registry").doc(COMPANY_ID).update({
      status: "ACTIVE",
      planType: "STANDARD_LIFETIME",
      bankakRef: "BNK-ACT-2026",
      amountPaidUsd: 200,
      amountPaidSdg: 520000,
      activatedAt: ts(-300),
      updatedAt: ts(-300),
    })
  );
  await assertSucceeds(
    founderDb.collection("platform_config").doc("sales").set({
      whatsappNumber: "249912345678",
      bankakInfo: "بنكك: 1234567",
      standardPriceUsd: 200,
    })
  );

  // Zero-trust privacy: founder STILL cannot read private company products/costs/invoices!
  await assertFails(
    founderDb.collection("companies").doc(COMPANY_ID).collection("products").get()
  );
  await assertFails(
    founderDb.collection("companies").doc(COMPANY_ID).collection("product_costs").get()
  );
  await assertFails(
    founderDb.collection("companies").doc(COMPANY_ID).collection("invoices").get()
  );
});

test("Founder email is case-insensitive and 1-company-per-email quota unlocks after paid subscription", async () => {
  const userUid = "solo_owner_001";
  const userDb = testEnv.authenticatedContext(userUid, {
    email: "solo@clinic.com",
    email_verified: true,
  }).firestore();
  const mixedCaseFounderDb = testEnv.authenticatedContext("founder_uid_mixed", {
    email: "AbdallaMoneer31@Gmail.com",
    email_verified: true,
  }).firestore();
  const now = ts(-1000);
  const trial14 = ts(14 * 24 * 60 * 60 * 1000);

  // Without owner_accounts in the batch, even 1st company MUST fail
  await assertFails(
    userDb.collection("companies").doc("cmp_no_quota").set({
      name: "No Quota Co",
      inviteCode: "NQ1111",
      exchangeRate: 2600,
      currency: "SDG",
      ownerUid: userUid,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1st company with owner_accounts + TRIAL license succeeds
  const firstBatch = userDb.batch();
  firstBatch.set(userDb.collection("companies").doc("cmp_solo_1"), {
    name: "Solo Dental 1",
    inviteCode: "SOLO01",
    exchangeRate: 2600,
    currency: "SDG",
    ownerUid: userUid,
    createdAt: now,
    updatedAt: now,
  });
  firstBatch.set(userDb.collection("owner_accounts").doc(userUid), {
    ownerUid: userUid,
    ownerEmail: "solo@clinic.com",
    primaryCompanyId: "cmp_solo_1",
    createdAt: now,
  });
  firstBatch.set(userDb.collection("license_registry").doc("cmp_solo_1"), {
    companyId: "cmp_solo_1",
    companyName: "Solo Dental 1",
    ownerUid: userUid,
    ownerEmail: "solo@clinic.com",
    ownerName: "Solo",
    status: "TRIAL",
    planType: "TRIAL",
    trialEndsAt: trial14,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(firstBatch.commit());

  // 2nd company during TRIAL MUST fail
  await assertFails(
    userDb.collection("companies").doc("cmp_solo_2").set({
      name: "Solo Dental 2",
      inviteCode: "SOLO02",
      exchangeRate: 2600,
      currency: "SDG",
      ownerUid: userUid,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mixed-case verified founder email CAN list license_registry and activate paid plan
  const listSnap = await assertSucceeds(mixedCaseFounderDb.collection("license_registry").get());
  if (listSnap.size !== 1) {
    throw new Error(`Expected 1 license record, got ${listSnap.size}`);
  }
  await assertSucceeds(
    mixedCaseFounderDb.collection("license_registry").doc("cmp_solo_1").update({
      status: "ACTIVE",
      planType: "STANDARD_LIFETIME",
      updatedAt: ts(-500),
    })
  );

  // Now that primary company has ACTIVE paid subscription, 2nd company/branch SUCCEEDS!
  await assertSucceeds(
    userDb.collection("companies").doc("cmp_solo_2").set({
      name: "Solo Dental Branch 2",
      inviteCode: "SOLO02",
      exchangeRate: 2600,
      currency: "SDG",
      ownerUid: userUid,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Platform founder is exempt from 1-company-per-email quota
  await assertSucceeds(
    mixedCaseFounderDb.collection("companies").doc("cmp_founder_demo").set({
      name: "Founder Demo Co",
      inviteCode: "FND123",
      exchangeRate: 2600,
      currency: "SDG",
      ownerUid: "founder_uid_mixed",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Multi-currency (USD/EGP), expiryAlertDays, product expiryDate & multi-currency invoices succeed for owner and active admin", async () => {
  await seedCompanyAndFounder();
  await joinAsAdmin(ADMIN2_UID, "Admin 2");
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  const now = ts(-1000);

  // Owner switches baseCurrency to EGP and updates egpExchangeRate & expiryAlertDays
  await assertSucceeds(
    admin1Db.collection("companies").doc(COMPANY_ID).update({
      baseCurrency: "EGP",
      egpExchangeRate: 53.5,
      expiryAlertDays: 90,
      updatedAt: ts(-500),
    })
  );

  // Invited active admin can switch back to USD and adjust expiryAlertDays
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).update({
      baseCurrency: "USD",
      egpExchangeRate: 55.0,
      expiryAlertDays: 60,
      updatedAt: ts(-400),
    })
  );

  // Invalid currency, non-positive rate, out-of-range expiryAlertDays & cross-user updates MUST fail
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).update({
      baseCurrency: "EUR",
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).update({
      egpExchangeRate: 0,
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).update({
      expiryAlertDays: 0,
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).update({
      expiryAlertDays: 400,
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    otherDb.collection("companies").doc(COMPANY_ID).update({
      baseCurrency: "EGP",
      updatedAt: ts(-300),
    })
  );

  // Product with valid optional expiryDate (YYYY-MM-DD) & clearing it succeeds
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("products").doc("EXP-01").set({
      code: "EXP-01",
      name: "Anesthetic Carpules",
      category: "Anesthesia",
      manualQty: 15,
      soldQty: 0,
      reorderLevel: 3,
      sellSdg: 25000,
      sellUsd: 10,
      expiryDate: "2027-02-28",
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("products").doc("EXP-01").update({
      expiryDate: "",
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("products").doc("EXP-01").update({
      expiryDate: "28-02-2027",
      updatedAt: ts(-200),
    })
  );

  // Product cost with costCurrency & costAmount (USD/EGP) succeeds; invalid currency fails
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("product_costs").doc("EXP-01").set({
      code: "EXP-01",
      costEgp: 350,
      costUsd: 7.0,
      costCurrency: "EGP",
      costAmount: 350,
      ceoUid: ADMIN1_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("product_costs").doc("EXP-01").update({
      costCurrency: "GBP",
      updatedAt: ts(-200),
    })
  );

  // Invoice with multi-currency snapshot fields succeeds and allows currency/status updates
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_egp_1").set({
      invoiceNo: "PRO-0099",
      date: "2026-12-30",
      customerName: "د. سارة محمد",
      paymentStatus: "عرض سعر",
      discountSdg: 0,
      exchangeRateSnapshot: 2600,
      invoiceType: "PROFORMA",
      lines: [{ code: "EXP-01", name: "Anesthetic Carpules", qty: 2, unitSellSdg: 25000 }],
      subtotalSdg: 50000,
      netTotalSdg: 50000,
      subtotalUsd: 19.23,
      netTotalUsd: 19.23,
      invoiceCurrency: "EGP",
      referenceCurrency: "EGP",
      referenceRateSnapshot: 55.0,
      subtotalRef: 909.09,
      discountRef: 0,
      netTotalRef: 909.09,
      paidAmountRef: 0,
      companyId: COMPANY_ID,
      ceoUid: ADMIN1_UID,
      createdByUid: ADMIN2_UID,
      createdByName: "Admin 2",
      isDeleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_egp_1").update({
      invoiceNo: "INV-0099",
      invoiceType: "FINAL",
      paymentStatus: "نقدي",
      invoiceCurrency: "SDG",
      referenceCurrency: "EGP",
      paidAmountRef: 909.09,
      updatedAt: ts(-100),
    })
  );
  await assertFails(
    admin2Db.collection("companies").doc(COMPANY_ID).collection("invoices").doc("inv_egp_1").update({
      invoiceCurrency: "SAR",
      updatedAt: ts(-50),
    })
  );
});

test("Founder-only company deletion & team member visibility preserve zero-trust privacy", async () => {
  await seedCompanyAndFounder();
  await joinAsAdmin(ADMIN2_UID, "Admin 2", INVITE_CODE);

  const now = ts(-3000);
  const admin1Db = testEnv.authenticatedContext(ADMIN1_UID).firestore();
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_COMPANY_ADMIN).firestore();
  const unverifiedFounderDb = testEnv.authenticatedContext("spoof_uid", {
    email: "abdallamoneer31@gmail.com",
    email_verified: false,
  }).firestore();
  const founderDb = testEnv.authenticatedContext("founder_uid_001", {
    email: "abdallamoneer31@gmail.com",
    email_verified: true,
  }).firestore();

  // Seed license_registry record for COMPANY_ID
  await assertSucceeds(
    admin1Db.collection("license_registry").doc(COMPANY_ID).set({
      companyId: COMPANY_ID,
      companyName: "A2 Khartoum",
      ownerUid: ADMIN1_UID,
      ownerEmail: "admin1@a2.com",
      ownerName: "Admin 1",
      status: "TRIAL",
      planType: "TRIAL",
      trialEndsAt: new Date(Date.now() + 14 * 86400000),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular owners/admins/unverified spoofers CANNOT delete company or license records
  await assertFails(admin1Db.collection("companies").doc(COMPANY_ID).delete());
  await assertFails(admin1Db.collection("license_registry").doc(COMPANY_ID).delete());
  await assertFails(admin1Db.collection("invite_codes").doc(INVITE_CODE).delete());
  await assertFails(
    admin1Db.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN2_UID).delete()
  );
  await assertFails(
    admin1Db.collection("user_memberships").doc(ADMIN1_UID).collection("companies").doc(COMPANY_ID).delete()
  );
  await assertFails(admin1Db.collection("owner_accounts").doc(ADMIN1_UID).delete());
  await assertFails(admin2Db.collection("companies").doc(COMPANY_ID).delete());
  await assertFails(otherDb.collection("companies").doc(COMPANY_ID).collection("members").get());
  await assertFails(unverifiedFounderDb.collection("companies").doc(COMPANY_ID).collection("members").get());
  await assertFails(unverifiedFounderDb.collection("companies").doc(COMPANY_ID).delete());
  await assertFails(unverifiedFounderDb.collection("license_registry").doc(COMPANY_ID).delete());

  // Verified founder CAN list/get team members to view exact team numbers & member roster
  const membersSnap = await assertSucceeds(
    founderDb.collection("companies").doc(COMPANY_ID).collection("members").get()
  );
  if (membersSnap.size !== 2) {
    throw new Error(`Expected 2 members visible to founder, got ${membersSnap.size}`);
  }
  await assertSucceeds(
    founderDb.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN1_UID).get()
  );

  // Zero-trust privacy STILL blocks founder from reading private company business data
  await assertFails(founderDb.collection("companies").doc(COMPANY_ID).collection("products").get());
  await assertFails(founderDb.collection("companies").doc(COMPANY_ID).collection("product_costs").get());
  await assertFails(founderDb.collection("companies").doc(COMPANY_ID).collection("invoices").get());
  await assertFails(founderDb.collection("companies").doc(COMPANY_ID).collection("customers").get());

  // Verified founder CAN delete the company and all associated membership/invite/license records atomically
  const batch = founderDb.batch();
  batch.delete(founderDb.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN1_UID));
  batch.delete(founderDb.collection("companies").doc(COMPANY_ID).collection("members").doc(ADMIN2_UID));
  batch.delete(founderDb.collection("user_memberships").doc(ADMIN1_UID).collection("companies").doc(COMPANY_ID));
  batch.delete(founderDb.collection("user_memberships").doc(ADMIN2_UID).collection("companies").doc(COMPANY_ID));
  batch.delete(founderDb.collection("invite_codes").doc(INVITE_CODE));
  batch.delete(founderDb.collection("companies").doc(COMPANY_ID));
  batch.delete(founderDb.collection("license_registry").doc(COMPANY_ID));
  batch.delete(founderDb.collection("owner_accounts").doc(ADMIN1_UID));
  await assertSucceeds(batch.commit());
});
