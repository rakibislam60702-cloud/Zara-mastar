const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "rakibul74348@gmail.com";
const ADMIN_UID = "admin_master_uid";
const USER_UID = "user_device_1";
const OTHER_UID = "user_device_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedSpoofContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function validDevicePayload(ownerUid, rkId, now) {
  return {
    ownerUid,
    rkId,
    deviceName: "Pixel 9",
    manufacturer: "Google",
    model: "Pixel 9",
    androidVersion: "15",
    appVersion: "2.4.0",
    firstRegisteredAt: now,
    lastActiveAt: now,
    online: true,
    vipActive: false,
    vipLifetime: false,
    redeemedKeyCode: "",
    blocked: false,
    reinstallDetected: false,
    clockRollbackDetected: false,
    tamperStatus: "CLEAN",
    updatedAt: now,
  };
}

function validKeyPayload(keyCode, now) {
  return {
    keyCode,
    durationType: "DAYS_30",
    durationDays: 30,
    status: "ACTIVE",
    createdByUid: ADMIN_UID,
    createdByEmail: ADMIN_EMAIL,
    createdAt: now,
    updatedAt: now,
    redeemedByDeviceId: "",
    redeemedByUid: "",
    revokedReason: "",
  };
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

test("1. Admin authorization: unauthenticated and spoofed unverified email rejected", async () => {
  const now = new Date(Date.now() - 1000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const spoofDb = unverifiedSpoofContext().firestore();
  const adminDb = adminContext().firestore();

  const lockData = {
    locked: true,
    reason: "Emergency maintenance",
    message: "Keyboard temporarily unavailable.",
    changedByUid: ADMIN_UID,
    changedByEmail: ADMIN_EMAIL,
    changedAt: now,
  };

  await assertFails(unauthDb.collection("system_config").doc("global_lock").get());
  await assertFails(unauthDb.collection("system_config").doc("global_lock").set(lockData));
  await assertFails(
    spoofDb.collection("system_config").doc("global_lock").set({
      ...lockData,
      changedByUid: "spoof_uid",
    })
  );
  await assertSucceeds(adminDb.collection("system_config").doc("global_lock").set(lockData));
});

test("2. Global lock & recovery: admin toggles lock, ordinary user can read only", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();

  await assertSucceeds(
    adminDb.collection("system_config").doc("global_lock").set({
      locked: true,
      reason: "Critical patch",
      message: "Temporarily paused for maintenance.",
      changedByUid: ADMIN_UID,
      changedByEmail: ADMIN_EMAIL,
      changedAt: now,
    })
  );

  await assertSucceeds(userDb.collection("system_config").doc("global_lock").get());
  await assertFails(
    userDb.collection("system_config").doc("global_lock").update({
      locked: false,
      changedByUid: USER_UID,
      changedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can unlock (recovery preserved)
  await assertSucceeds(
    adminDb.collection("system_config").doc("global_lock").update({
      locked: false,
      reason: "Issue resolved",
      message: "Keyboard operational.",
      changedByUid: ADMIN_UID,
      changedByEmail: ADMIN_EMAIL,
      changedAt: new Date(Date.now() - 500),
    })
  );
});

test("3. Single key generation, redemption, duplicate rejection, and revocation", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    userDb.collection("devices").doc("RK-DEV1").set(validDevicePayload(USER_UID, "RK-DEV1", now))
  );
  await assertSucceeds(
    otherDb.collection("devices").doc("RK-DEV2").set(validDevicePayload(OTHER_UID, "RK-DEV2", now))
  );

  const keyCode = "ZARA-ABCD-EFGH-JKLM";
  // Ordinary user cannot generate keys
  await assertFails(
    userDb.collection("special_keys").doc(keyCode).set({
      ...validKeyPayload(keyCode, now),
      createdByUid: USER_UID,
    })
  );

  // Admin generates ONE active key
  await assertSucceeds(
    adminDb.collection("special_keys").doc(keyCode).set(validKeyPayload(keyCode, now))
  );

  // Ordinary user cannot list all keys
  await assertFails(userDb.collection("special_keys").get());
  // Admin can list all keys
  await assertSucceeds(adminDb.collection("special_keys").get());

  // Cannot redeem using someone else's device
  await assertFails(
    userDb.collection("special_keys").doc(keyCode).update({
      status: "REDEEMED",
      redeemedByDeviceId: "RK-DEV2",
      redeemedByUid: USER_UID,
      redeemedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid single redemption by device owner succeeds
  await assertSucceeds(
    userDb.collection("special_keys").doc(keyCode).update({
      status: "REDEEMED",
      redeemedByDeviceId: "RK-DEV1",
      redeemedByUid: USER_UID,
      redeemedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Duplicate redemption must be rejected
  await assertFails(
    otherDb.collection("special_keys").doc(keyCode).update({
      status: "REDEEMED",
      redeemedByDeviceId: "RK-DEV2",
      redeemedByUid: OTHER_UID,
      redeemedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin revokes key
  await assertSucceeds(
    adminDb.collection("special_keys").doc(keyCode).update({
      status: "REVOKED",
      revokedReason: "Chargeback",
      revokedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("4. Device isolation, self-VIP escalation block, and admin block/revoke", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Ordinary user cannot self-grant VIP on create
  await assertFails(
    userDb.collection("devices").doc("RK-CHEAT").set({
      ...validDevicePayload(USER_UID, "RK-CHEAT", now),
      vipActive: true,
    })
  );

  // Normal registration succeeds
  await assertSucceeds(
    userDb.collection("devices").doc("RK-1001").set(validDevicePayload(USER_UID, "RK-1001", now))
  );

  // Cross-user read/list blocked
  await assertFails(otherDb.collection("devices").doc("RK-1001").get());
  await assertFails(otherDb.collection("devices").get());

  // Own query with ownerUid filter succeeds
  await assertSucceeds(
    userDb.collection("devices").where("ownerUid", "==", USER_UID).get()
  );

  // Owner cannot self-escalate VIP or unblock self
  await assertFails(
    userDb.collection("devices").doc("RK-1001").update({
      vipActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner heartbeat update allowed
  await assertSucceeds(
    userDb.collection("devices").doc("RK-1001").update({
      online: false,
      lastActiveAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can list all devices, grant VIP, revoke VIP, block/unblock
  await assertSucceeds(adminDb.collection("devices").get());
  await assertSucceeds(
    adminDb.collection("devices").doc("RK-1001").update({
      vipActive: true,
      blocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    adminDb.collection("devices").doc("RK-1001").update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("5. Immutable activity logs & ad settings authorization", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();

  const adPayload = {
    globalAdsDisabled: false,
    vipAdFreeEnabled: true,
    bannerEnabled: true,
    interstitialEnabled: false,
    bannerPlacementName: "Keyboard Top Banner",
    interstitialPlacementName: "Theme Change Interstitial",
    adMobIntegrated: false,
    changedByUid: ADMIN_UID,
    changedByEmail: ADMIN_EMAIL,
    updatedAt: now,
  };

  await assertFails(
    userDb.collection("system_config").doc("ad_settings").set({
      ...adPayload,
      changedByUid: USER_UID,
    })
  );
  await assertSucceeds(adminDb.collection("system_config").doc("ad_settings").set(adPayload));
  await assertSucceeds(userDb.collection("system_config").doc("ad_settings").get());

  // Audit log append-only for admin; update/delete blocked even for admin
  const logPayload = {
    actionType: "AD_SETTINGS_CHANGED",
    summary: "Updated ad placements",
    targetId: "ad_settings",
    details: "Disabled interstitial placement",
    actorUid: ADMIN_UID,
    actorEmail: ADMIN_EMAIL,
    createdAt: now,
  };

  await assertFails(
    userDb.collection("activity_logs").doc("log_1").set({
      ...logPayload,
      actorUid: USER_UID,
    })
  );
  await assertSucceeds(adminDb.collection("activity_logs").doc("log_1").set(logPayload));
  await assertFails(adminDb.collection("activity_logs").doc("log_1").update({ summary: "tampered" }));
  await assertFails(adminDb.collection("activity_logs").doc("log_1").delete());
  await assertFails(userDb.collection("activity_logs").get());
  await assertSucceeds(adminDb.collection("activity_logs").get());
});
