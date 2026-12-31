const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_01";
const BOB_UID = "bob_other_org_02";
const ORG_ID = "org_hazora_hq";
const SITE_ID = "site_bldg_1";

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

function baseOrgPayload(ownerUid = ALICE_UID) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerUid,
    name: "Apex Safety Corp",
    industryProfile: "INDUSTRIAL",
    planTier: "PRO",
    seatLimit: 50,
    siteLimit: 10,
    memberUids: [ownerUid],
    memberRoles: { [ownerUid]: "ADMIN" },
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("organizations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("organizations").doc(ORG_ID).set(baseOrgPayload()));
});

test("User profile isolation: owner can create/update, cross-user denied, shadow field rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Director",
      email: "alice@example.com",
      preferredLanguage: "en",
      darkModeEnabled: false,
      demoModeEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ar",
      darkModeEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: new Date(Date.now() - 500) }));

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Shadow/unexpected field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isSuperAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Organization tenant isolation & admin role enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Admin can create org with self in memberUids & memberRoles
  await assertSucceeds(aliceDb.collection("organizations").doc(ORG_ID).set(baseOrgPayload(ALICE_UID)));

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("organizations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("organizations").get());

  // Cross-tenant read/update/delete denied
  await assertFails(bobDb.collection("organizations").doc(ORG_ID).get());
  await assertFails(
    bobDb.collection("organizations").doc(ORG_ID).update({
      name: "Bob Takeover",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("organizations").doc(ORG_ID).delete());

  // Non-admin self-assignment during create fails
  await assertFails(
    bobDb.collection("organizations").doc("org_fake").set({
      ...baseOrgPayload(BOB_UID),
      memberRoles: { [BOB_UID]: "VIEWER" },
    })
  );
});

test("Assets, immutable inspections, occupants, near-misses & SOS alerts enforce org membership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("organizations").doc(ORG_ID).set(baseOrgPayload(ALICE_UID)));

  // Site
  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_ID).collection("sites").doc(SITE_ID).set({
      orgId: ORG_ID,
      ownerUid: ALICE_UID,
      name: "Building 1 HQ",
      address: "100 Safety Blvd",
      floors: ["FL_1", "FL_2", "FL_3", "OUTDOOR"],
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Asset (NO @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_ID).collection("assets").doc("ID_014").set({
      orgId: ORG_ID,
      siteId: SITE_ID,
      floorId: "FL_2",
      name: "CO2 Extinguisher",
      subtype: "EXT_CO2",
      locationDescription: "Corridor B",
      tagPayload: "HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_014|PASS|2026-10-24",
      status: "PASS",
      lastInspectionDate: "2026-10-24",
      expiryDate: "2027-10-24",
      hydrostaticDueDate: "2028-10-24",
      daysUntilExpiry: 180,
      pressurePsi: 195,
      allowedFireClasses: ["B", "C"],
      fatalHazards: ["Confined space"],
      passSteps: ["Pull", "Aim", "Squeeze", "Sweep"],
      operationalInstructions: "Aim at base of fire.",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Extra `id` field rejected
  await assertFails(
    aliceDb.collection("organizations").doc(ORG_ID).collection("assets").doc("ID_999").set({
      id: "ID_999",
      orgId: ORG_ID,
      siteId: SITE_ID,
      floorId: "FL_2",
      name: "Bad Asset",
      subtype: "EXT_CO2",
      locationDescription: "Corridor B",
      tagPayload: "HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_999|PASS|2026-10-24",
      status: "PASS",
      lastInspectionDate: "2026-10-24",
      expiryDate: "2027-10-24",
      hydrostaticDueDate: "2028-10-24",
      daysUntilExpiry: 180,
      pressurePsi: 195,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped asset list query succeeds; Bob denied
  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_ID).collection("assets").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("organizations").doc(ORG_ID).collection("assets").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Immutable inspection log
  const inspRef = aliceDb.collection("organizations").doc(ORG_ID).collection("inspections").doc("insp_01");
  await assertSucceeds(
    inspRef.set({
      orgId: ORG_ID,
      siteId: SITE_ID,
      assetId: "ID_014",
      inspectorUid: ALICE_UID,
      inspectorName: "Alice Director",
      status: "PASS",
      checklistSummary: "5/5 passed",
      notes: "Pressure nominal",
      photoLocalPath: "/data/user/0/photo_01.jpg",
      photoSha256: "abc123def456",
      memberUids: [ALICE_UID],
      createdAt: now,
    })
  );
  await assertFails(inspRef.update({ notes: "Tampered" }));

  // Occupant (clean boolean fields without `is` prefix)
  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_ID).collection("occupants").doc("occ_01").set({
      orgId: ORG_ID,
      siteId: SITE_ID,
      name: "Omar Hassan",
      role: "Engineer",
      assignedZone: "FL_2",
      peepMobility: false,
      safeFlag: false,
      visitorFlag: false,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // SOS Alert terminal state locking
  const alertRef = aliceDb.collection("organizations").doc(ORG_ID).collection("distressAlerts").doc("sos_01");
  await assertSucceeds(
    alertRef.set({
      orgId: ORG_ID,
      siteId: SITE_ID,
      senderUid: ALICE_UID,
      senderName: "Alice Director",
      floorLocation: "Floor 2 Corridor B",
      status: "ACTIVE",
      triageNote: "Smoke near Exit B",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alertRef.update({
      status: "RESOLVED",
      triageNote: "Cleared by wardens",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alertRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
