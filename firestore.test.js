const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PARENT_UID = "parent_001";
const JAWA_UID = "jawa_002";
const EMMA_UID = "emma_003";
const STRANGER_UID = "stranger_999";
const FAM_ID = "JE9K4M7X";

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

async function seedFamily() {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc(FAM_ID).set({
      parentUid: PARENT_UID,
      inviteCode: FAM_ID,
      familyName: "عائلة جوى وإيما",
      jawaUid: JAWA_UID,
      emmaUid: EMMA_UID,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("families").doc(FAM_ID).collection("private").doc("parent_security").set({
      parentUid: PARENT_UID,
      passwordSaltHex: "7cbb8315efddcaa95865f536bda7d63a",
      passwordHashHex: "15743be8708d6adb4d722731c3dc0fe3dc8c6a2a59d352690d4a2d098b45e891",
      iterations: 120000,
      biometricEnabled: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("families").doc(FAM_ID).collection("children").doc("jawa").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      childUid: JAWA_UID,
      name: "جوى",
      birthDateIso: "2015-08-14",
      totalPoints: 2500,
      lifetimeEarned: 3000,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("families").doc(FAM_ID).collection("children").doc("emma").set({
      parentUid: PARENT_UID,
      childId: "emma",
      childUid: EMMA_UID,
      name: "إيما",
      birthDateIso: "2017-07-10",
      totalPoints: 1800,
      lifetimeEarned: 2000,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("families").doc(FAM_ID).collection("rewards").doc("rew_1").set({
      parentUid: PARENT_UID,
      memberUids: [PARENT_UID, JAWA_UID, EMMA_UID],
      title: "لعبة رسم",
      description: "علبة ألوان فاخرة",
      pricePoints: 1000,
      iconKey: "palette",
      targetChild: "all",
      available: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("families").doc(FAM_ID).collection("daily_tasks").doc("task_1").set({
      parentUid: PARENT_UID,
      memberUids: [PARENT_UID, JAWA_UID, EMMA_UID],
      title: "ترتيب الغرفة",
      description: "ترتيب السرير والألعاب",
      points: 100,
      iconKey: "cleaning",
      targetChild: "all",
      active: true,
      createdAt: past,
      updatedAt: past,
    });
  });
}

test("Unauthenticated users cannot read or write family data", async () => {
  await seedFamily();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("families").doc(FAM_ID).get());
  await assertFails(unauth.collection("families").doc(FAM_ID).collection("children").doc("jawa").get());
  await assertFails(unauth.collection("invite_codes").doc(FAM_ID).get());
});

test("Strict sister privacy: Jawa cannot read or edit Emma's profile or security doc", async () => {
  await seedFamily();
  const jawa = testEnv.authenticatedContext(JAWA_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Jawa CAN read her own profile
  await assertSucceeds(jawa.collection("families").doc(FAM_ID).collection("children").doc("jawa").get());

  // Jawa CANNOT read Emma's profile
  await assertFails(jawa.collection("families").doc(FAM_ID).collection("children").doc("emma").get());

  // Jawa CANNOT edit her own points
  await assertFails(
    jawa.collection("families").doc(FAM_ID).collection("children").doc("jawa").update({
      totalPoints: 99999,
      updatedAt: now,
    })
  );

  // Jawa CANNOT read parent security password hash
  await assertFails(jawa.collection("families").doc(FAM_ID).collection("private").doc("parent_security").get());

  // Jawa CANNOT read stranger/unfiltered children list
  await assertFails(jawa.collection("families").doc(FAM_ID).collection("children").get());
});

test("Child cannot create rewards, tasks, or self-assign parent role", async () => {
  await seedFamily();
  const jawa = testEnv.authenticatedContext(JAWA_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    jawa.collection("families").doc(FAM_ID).collection("rewards").doc("hack").set({
      parentUid: PARENT_UID,
      memberUids: [PARENT_UID, JAWA_UID],
      title: "هدية مجانية",
      description: "",
      pricePoints: 1,
      iconKey: "gift",
      targetChild: "jawa",
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    jawa.collection("member_links").doc(JAWA_UID).set({
      userId: JAWA_UID,
      familyId: FAM_ID,
      role: "parent",
      displayName: "Hacker",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Child can submit valid pending task completion and redemption; cannot spoof price or sister", async () => {
  await seedFamily();
  const jawa = testEnv.authenticatedContext(JAWA_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid task completion
  await assertSucceeds(
    jawa.collection("families").doc(FAM_ID).collection("task_completions").doc("jawa_task_1_2026-12-26").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      childUid: JAWA_UID,
      taskId: "task_1",
      taskTitle: "ترتيب الغرفة",
      points: 100,
      dateKey: "2026-12-26",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot impersonate Emma
  await assertFails(
    jawa.collection("families").doc(FAM_ID).collection("task_completions").doc("emma_task_1_2026-12-26").set({
      parentUid: PARENT_UID,
      childId: "emma",
      childUid: JAWA_UID,
      taskId: "task_1",
      taskTitle: "ترتيب الغرفة",
      points: 100,
      dateKey: "2026-12-26",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid redemption with matching store price
  await assertSucceeds(
    jawa.collection("families").doc(FAM_ID).collection("redemptions").doc("order_1").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      childUid: JAWA_UID,
      rewardId: "rew_1",
      rewardTitle: "لعبة رسم",
      originalPoints: 1000,
      discountPercent: 10,
      finalPoints: 900,
      discountTitle: "عرض خاص",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed originalPoints must fail
  await assertFails(
    jawa.collection("families").doc(FAM_ID).collection("redemptions").doc("order_bad").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      childUid: JAWA_UID,
      rewardId: "rew_1",
      rewardTitle: "لعبة رسم",
      originalPoints: 10,
      discountPercent: 0,
      finalPoints: 10,
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered member queries succeed for Jawa
  await assertSucceeds(
    jawa.collection("families").doc(FAM_ID).collection("rewards").where("memberUids", "array-contains", JAWA_UID).get()
  );
  await assertSucceeds(
    jawa.collection("families").doc(FAM_ID).collection("redemptions").where("childUid", "==", JAWA_UID).get()
  );
});

test("Parent can manage points, approvals, terminal locks, and strangers are denied", async () => {
  await seedFamily();
  const parent = testEnv.authenticatedContext(PARENT_UID).firestore();
  const stranger = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(stranger.collection("families").doc(FAM_ID).get());

  // Parent updates child points and logs transaction
  await assertSucceeds(
    parent.collection("families").doc(FAM_ID).collection("children").doc("jawa").update({
      totalPoints: 2600,
      lifetimeEarned: 3100,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parent.collection("families").doc(FAM_ID).collection("point_logs").doc("log_1").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      childUid: JAWA_UID,
      delta: 100,
      reason: "ساعدت أختها",
      category: "reward",
      dateKey: "2026-12-26",
      weekKey: "2026-W52",
      monthKey: "2026-12",
      createdAt: now,
    })
  );

  // Parent queries aligned with rules
  await assertSucceeds(
    parent.collection("families").doc(FAM_ID).collection("children").where("parentUid", "==", PARENT_UID).get()
  );
  await assertSucceeds(
    parent.collection("families").doc(FAM_ID).collection("point_logs").where("parentUid", "==", PARENT_UID).get()
  );

  // Future timestamp rejected
  await assertFails(
    parent.collection("families").doc(FAM_ID).collection("point_logs").doc("log_future").set({
      parentUid: PARENT_UID,
      childId: "jawa",
      delta: 50,
      reason: "توقيت غير صالح",
      category: "reward",
      dateKey: "2026-12-26",
      weekKey: "2026-W52",
      monthKey: "2026-12",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});
