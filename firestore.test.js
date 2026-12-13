const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_subha_1";
const ADMIN_2_UID = "admin_anup_2";
const CLIENT_A_UID = "client_rahul_123";
const CLIENT_B_UID = "client_priya_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "iamsubha4200@gmail.com",
    email_verified: true,
  });
}

function secondAdminContext() {
  return testEnv.authenticatedContext(ADMIN_2_UID, {
    email: "sanpuianup88@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: "iamsubha4200@gmail.com",
    email_verified: false,
  });
}

function clientContext(uid, email) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function samplePhotoPayload(overrides = {}) {
  const ts = pastDate(5000);
  return {
    title: "Royal Bridal Portrait",
    folder: "Portraits",
    visibility: "SINGLE_CLIENT",
    assignedUids: [CLIENT_A_UID],
    publicAccess: false,
    allowDownload: false,
    priceInr: 5,
    imageSource: "res:img_showcase_portrait",
    hasEditedVersion: false,
    exifCamera: "Canon EOS 1500D",
    exifLens: "50mm f/1.8",
    exifAperture: "f/1.8",
    exifShutter: "1/500s",
    exifIso: "ISO 100",
    widthPx: 4000,
    heightPx: 5333,
    fileSizeLabel: "6.4 MB",
    proofingMode: true,
    uploadedByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated users are blocked from all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("studio_config").doc("main").get());
  await assertFails(db.collection("photos").where("publicAccess", "==", true).get());
  await assertFails(db.collection("users").doc(CLIENT_A_UID).get());
  await assertFails(db.collection("unlock_requests").where("userId", "==", CLIENT_A_UID).get());
});

test("Email spoofing attack (unverified admin email) is strictly rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("studio_config").doc("main").set({
      watermarkX: 0.5,
      watermarkY: 0.5,
      watermarkScale: 0.35,
      watermarkOpacity: 0.75,
      proofingMode: true,
      razorpayBaseUrl: "https://razorpay.me/@subhajitsanpui",
      pricePerPhoto: 5,
      whatsappUrl: "https://wa.me/919876543210",
      studioName: "SubhaFrame Studio",
      updatedAt: pastDate(),
    })
  );
  await assertFails(spoofDb.collection("photos").doc("photo_1").set(samplePhotoPayload()));
});

test("Both Super Admins can write studio_config and photos; clients can only read studio_config", async () => {
  const adminDb = adminContext().firestore();
  const admin2Db = secondAdminContext().firestore();
  const clientDb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();

  await assertSucceeds(
    adminDb.collection("studio_config").doc("main").set({
      watermarkX: 0.5,
      watermarkY: 0.5,
      watermarkScale: 0.3,
      watermarkOpacity: 0.75,
      proofingMode: true,
      razorpayBaseUrl: "https://razorpay.me/@subhajitsanpui",
      pricePerPhoto: 5,
      whatsappUrl: "https://wa.me/919876543210",
      studioName: "SubhaFrame Studio",
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    admin2Db.collection("studio_config").doc("main").update({
      watermarkOpacity: 0.65,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(clientDb.collection("studio_config").doc("main").get());
  await assertFails(
    clientDb.collection("studio_config").doc("main").update({
      pricePerPhoto: 1,
      updatedAt: pastDate(500),
    })
  );
});

test("User profiles enforce PII isolation, ghost-field blocking, and admin listing", async () => {
  const clientADb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();
  const clientBDb = clientContext(CLIENT_B_UID, "priya@example.com").firestore();
  const adminDb = adminContext().firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    clientADb.collection("users").doc(CLIENT_A_UID).set({
      uid: CLIENT_A_UID,
      email: "rahul@example.com",
      displayName: "Rahul Sen",
      phone: "+91 9876543210",
      onboardingComplete: true,
      darkModeEnabled: false,
      online: true,
      lastLat: 22.5726,
      lastLng: 88.3639,
      locationLabel: "Kolkata, WB",
      gpsVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    clientADb.collection("users").doc(CLIENT_A_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    clientADb.collection("users").doc(CLIENT_A_UID).update({
      darkModeEnabled: true,
      updatedAt: pastDate(1000),
    })
  );

  // Client B cannot read Client A or list users
  await assertFails(clientBDb.collection("users").doc(CLIENT_A_UID).get());
  await assertFails(clientBDb.collection("users").get());

  // Super Admin can list all clients
  await assertSucceeds(adminDb.collection("users").get());
});

test("Photos enforce visibility scoping for client queries and block client writes", async () => {
  const adminDb = adminContext().firestore();
  const clientADb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();
  const clientBDb = clientContext(CLIENT_B_UID, "priya@example.com").firestore();

  await assertSucceeds(
    adminDb.collection("photos").doc("photo_private_a").set(samplePhotoPayload())
  );
  await assertSucceeds(
    adminDb.collection("photos").doc("photo_public_1").set(
      samplePhotoPayload({
        title: "Public Showcase Frame",
        folder: "Public Showcase",
        visibility: "PUBLIC",
        assignedUids: [],
        publicAccess: true,
      })
    )
  );

  // Client A aligned queries succeed
  await assertSucceeds(
    clientADb.collection("photos").where("assignedUids", "array-contains", CLIENT_A_UID).get()
  );
  await assertSucceeds(
    clientADb.collection("photos").where("publicAccess", "==", true).get()
  );

  // Unfiltered query fails for non-admin
  await assertFails(clientADb.collection("photos").get());

  // Client B cannot read Client A's private photo
  await assertFails(clientBDb.collection("photos").doc("photo_private_a").get());

  // Client A cannot self-unlock download
  await assertFails(
    clientADb.collection("photos").doc("photo_private_a").update({
      allowDownload: true,
      updatedAt: pastDate(500),
    })
  );

  // Admin can unlock download and upload edited version
  await assertSucceeds(
    adminDb.collection("photos").doc("photo_private_a").update({
      allowDownload: true,
      hasEditedVersion: true,
      editedImageSource: "res:img_showcase_couple_after",
      updatedAt: pastDate(500),
    })
  );
});

test("Unlock requests and edit requests enforce PENDING creation and Admin-only approval", async () => {
  const adminDb = adminContext().firestore();
  const clientADb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();
  const clientBDb = clientContext(CLIENT_B_UID, "priya@example.com").firestore();

  await assertSucceeds(
    adminDb.collection("photos").doc("photo_42").set(samplePhotoPayload())
  );

  const ts = pastDate(3000);
  // Client cannot create pre-approved unlock request
  await assertFails(
    clientADb.collection("unlock_requests").doc("req_bad").set({
      userId: CLIENT_A_UID,
      clientName: "Rahul Sen",
      clientEmail: "rahul@example.com",
      photoId: "photo_42",
      photoTitle: "Royal Bridal Portrait",
      amountInr: 5,
      transactionId: "pay_123456",
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client creates PENDING unlock request
  await assertSucceeds(
    clientADb.collection("unlock_requests").doc("req_1").set({
      userId: CLIENT_A_UID,
      clientName: "Rahul Sen",
      clientEmail: "rahul@example.com",
      photoId: "photo_42",
      photoTitle: "Royal Bridal Portrait",
      amountInr: 5,
      transactionId: "pay_RZP98765",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client cannot self-approve
  await assertFails(
    clientADb.collection("unlock_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Client B cannot read Client A's request
  await assertFails(clientBDb.collection("unlock_requests").doc("req_1").get());

  // Admin approves
  await assertSucceeds(
    adminDb.collection("unlock_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Edit request creation & admin resolution
  await assertSucceeds(
    clientADb.collection("edit_requests").doc("edit_1").set({
      userId: CLIENT_A_UID,
      clientName: "Rahul Sen",
      photoId: "photo_42",
      photoTitle: "Royal Bridal Portrait",
      message: "Please soften highlights and warm up skin tones",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("edit_requests").doc("edit_1").update({
      status: "RESOLVED",
      adminNote: "Retouched and uploaded to Before/After comparison",
      updatedAt: pastDate(500),
    })
  );

  // Favorites creation & scoped query
  await assertSucceeds(
    clientADb.collection("favorites").doc(`${CLIENT_A_UID}_photo_42`).set({
      userId: CLIENT_A_UID,
      photoId: "photo_42",
      clientName: "Rahul Sen",
      photoTitle: "Royal Bridal Portrait",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    clientADb.collection("favorites").where("userId", "==", CLIENT_A_UID).get()
  );
  await assertFails(clientBDb.collection("favorites").get());
});

test("Album Submissions, Lossless Video Uploads, and SendGrid Email Logs enforce strict permissions", async () => {
  const adminDb = adminContext().firestore();
  const clientADb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();
  const clientBDb = clientContext(CLIENT_B_UID, "priya@example.com").firestore();
  const ts = pastDate(3000);

  // Admin uploads lossless video metadata
  await assertSucceeds(
    adminDb.collection("photos").doc("video_01").set(
      samplePhotoPayload({
        title: "Wedding Highlight Reel 4K",
        folder: "Videos",
        mediaType: "VIDEO",
        mimeType: "video/mp4",
        chunkCount: 3,
        thumbnailSource: "blob:video_01_thumb",
        videoDurationLabel: "02:14",
        imageSource: "blob:video_01_chunk_0",
        fileSizeLabel: "42.8 MB Lossless",
      })
    )
  );

  // Client submits final Album Selection & Mood Board list
  await assertSucceeds(
    clientADb.collection("album_submissions").doc("album_sub_1").set({
      userId: CLIENT_A_UID,
      clientName: "Rahul Sen",
      clientEmail: "rahul@example.com",
      albumTitle: "Royal Wedding Main Album",
      finishStyle: "Velvet Matte",
      notes: "Golden cover embossing with 40 spreads",
      photoIds: ["photo_42"],
      photoTitles: ["Royal Bridal Portrait"],
      photoCount: 1,
      status: "SUBMITTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client cannot self-mark READY_FOR_PRINT; Client B cannot read Client A's submission
  await assertFails(
    clientADb.collection("album_submissions").doc("album_sub_1").update({
      status: "READY_FOR_PRINT",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(clientBDb.collection("album_submissions").doc("album_sub_1").get());

  // Admin updates submission status and logs SendGrid email notification
  await assertSucceeds(
    adminDb.collection("album_submissions").doc("album_sub_1").update({
      status: "IN_DESIGN",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("email_notifications").doc("mail_1").set({
      recipientEmail: "rahul@example.com",
      recipientName: "Rahul Sen",
      eventType: "NEW_UPLOAD",
      subject: "Your SubhaFrame Studio Vault Has New Deliveries",
      status: "QUEUED",
      createdAt: ts,
    })
  );
  await assertFails(clientADb.collection("email_notifications").doc("mail_1").get());
});

test("Studio Notifications enforce Admin-only broadcast/targeting and strict client scoping", async () => {
  const adminDb = adminContext().firestore();
  const clientADb = clientContext(CLIENT_A_UID, "rahul@example.com").firestore();
  const clientBDb = clientContext(CLIENT_B_UID, "priya@example.com").firestore();
  const ts = pastDate(2000);

  // Admin sends broadcast notification to ALL users
  await assertSucceeds(
    adminDb.collection("studio_notifications").doc("notif_all_1").set({
      title: "New Studio Delivery Ready",
      message: "Your high-resolution photographs have been curated and uploaded.",
      targetScope: "ALL",
      targetUids: [],
      broadcastAll: true,
      senderName: "SMART SUBHA",
      senderUid: ADMIN_UID,
      priority: "NORMAL",
      createdAt: ts,
    })
  );

  // Admin sends private notification strictly to Client A
  await assertSucceeds(
    adminDb.collection("studio_notifications").doc("notif_private_a").set({
      title: "Private Wedding Film Ready",
      message: "Your 4K lossless highlight film is live in your vault.",
      targetScope: "SPECIFIC",
      targetUids: [CLIENT_A_UID],
      broadcastAll: false,
      senderName: "SMART SUBHA",
      senderUid: ADMIN_UID,
      priority: "URGENT",
      createdAt: ts,
    })
  );

  // Both clients can read broadcast notification via scoped query
  await assertSucceeds(
    clientADb.collection("studio_notifications").where("broadcastAll", "==", true).get()
  );
  await assertSucceeds(
    clientBDb.collection("studio_notifications").where("broadcastAll", "==", true).get()
  );

  // Client A can read their targeted notification; Client B is strictly blocked
  await assertSucceeds(
    clientADb.collection("studio_notifications").where("targetUids", "array-contains", CLIENT_A_UID).get()
  );
  await assertSucceeds(
    clientADb.collection("studio_notifications").doc("notif_private_a").get()
  );
  await assertFails(
    clientBDb.collection("studio_notifications").doc("notif_private_a").get()
  );

  // Clients cannot send, update, or delete notifications
  await assertFails(
    clientADb.collection("studio_notifications").doc("notif_client_hack").set({
      title: "Fake Broadcast",
      message: "Should be blocked",
      targetScope: "ALL",
      targetUids: [],
      broadcastAll: true,
      senderName: "Rahul",
      senderUid: CLIENT_A_UID,
      priority: "URGENT",
      createdAt: ts,
    })
  );
  await assertFails(
    clientADb.collection("studio_notifications").doc("notif_all_1").delete()
  );

  // Admin can delete notification
  await assertSucceeds(
    adminDb.collection("studio_notifications").doc("notif_all_1").delete()
  );
});


