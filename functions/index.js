const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const sgMail = require("@sendgrid/mail");

admin.initializeApp();

const DATABASE_ID =
  process.env.DATABASE_ID ||
  "ai-studio-android-subhafra-03b62c8e-2cbd-4c87-ae23-d3bd11af7da4";
const VAULT_URL = process.env.VAULT_APP_URL || "https://smartsubha.ai.studio";
const FROM_EMAIL = process.env.SENDGRID_FROM_EMAIL || "studio@smartsubha.ai.studio";
const sendgridApiKey = defineSecret("SENDGRID_API_KEY");

function getDb() {
  return admin.firestore(admin.app(), DATABASE_ID);
}

function escapeHtml(value) {
  return String(value || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function buildLuxuryHtmlEmail({ headline, badge, recipientName, bodyText, highlightTitle, highlightMeta, ctaLabel, ctaUrl }) {
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>${escapeHtml(headline)}</title>
</head>
<body style="margin:0;padding:0;background-color:#F7F6F2;font-family:'Helvetica Neue',Helvetica,Arial,sans-serif;color:#111827;">
  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="padding:36px 16px;">
    <tr>
      <td align="center">
        <table role="presentation" width="100%" style="max-width:560px;background:#FFFFFF;border-radius:22px;border:1px solid #E5E2DC;overflow:hidden;box-shadow:0 14px 36px rgba(15,76,92,0.08);">
          <tr>
            <td align="center" style="background:#0D1114;padding:30px 24px;">
              <div style="display:inline-block;border:1.5px solid #C89B54;border-radius:999px;padding:10px 22px;color:#F7F6F2;letter-spacing:3px;font-size:12px;font-weight:700;">
                SUBHA Frame STUDIO
              </div>
              <div style="margin-top:8px;color:#C89B54;font-size:11px;letter-spacing:2.4px;font-weight:600;">
                SMART SUBHA &reg;
              </div>
            </td>
          </tr>
          <tr>
            <td style="padding:30px 28px 26px;">
              <span style="display:inline-block;background:#E6F4F1;color:#0F4C5C;font-size:11px;font-weight:700;letter-spacing:1.2px;padding:6px 12px;border-radius:999px;text-transform:uppercase;">
                ${escapeHtml(badge)}
              </span>
              <h1 style="margin:16px 0 10px;font-family:Georgia,'Times New Roman',serif;font-size:24px;line-height:1.25;color:#111827;">
                ${escapeHtml(headline)}
              </h1>
              <p style="margin:0 0 16px;font-size:15px;line-height:1.6;color:#4B5563;">
                Hello ${escapeHtml(recipientName)},<br/>${escapeHtml(bodyText)}
              </p>
              <table role="presentation" width="100%" style="background:#F7F6F2;border:1px solid #E5E2DC;border-radius:14px;margin:18px 0;">
                <tr>
                  <td style="padding:16px 18px;">
                    <div style="font-size:14px;font-weight:700;color:#111827;">${escapeHtml(highlightTitle)}</div>
                    <div style="margin-top:4px;font-size:12px;color:#6B7280;">${escapeHtml(highlightMeta)}</div>
                  </td>
                </tr>
              </table>
              <table role="presentation" cellspacing="0" cellpadding="0" style="margin:24px 0 12px;">
                <tr>
                  <td align="center" style="background:#0F4C5C;border-radius:12px;">
                    <a href="${escapeHtml(ctaUrl)}" style="display:inline-block;padding:14px 26px;font-size:14px;font-weight:700;color:#FFFFFF;text-decoration:none;letter-spacing:0.3px;">
                      ${escapeHtml(ctaLabel)}
                    </a>
                  </td>
                </tr>
              </table>
              <p style="margin:18px 0 0;font-size:12px;color:#6B7280;line-height:1.5;">
                Need personal assistance? Message Smart Subha on WhatsApp at
                <a href="https://wa.me/919641695332" style="color:#0F766E;font-weight:600;text-decoration:none;">+91 96416 95332</a>.
              </p>
            </td>
          </tr>
          <tr>
            <td align="center" style="background:#F0EEE8;padding:16px 24px;font-size:11px;color:#6B7280;">
              SubhaFrame Studio &bull; SMART SUBHA &reg; &bull; Private High-Resolution Client Vault
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`;
}

async function sendAndAuditEmail({ to, recipientName, subject, html, eventType }) {
  const db = getDb();
  const key = sendgridApiKey.value();
  let status = "QUEUED";
  if (key && !key.startsWith("SG.REPLACE")) {
    try {
      sgMail.setApiKey(key);
      await sgMail.send({
        to,
        from: { email: FROM_EMAIL, name: "SubhaFrame Studio • SMART SUBHA" },
        subject,
        html,
      });
      status = "SENT";
    } catch (err) {
      console.error("SendGrid dispatch error:", err);
      status = "FAILED";
    }
  }
  await db.collection("email_notifications").add({
    recipientEmail: to,
    recipientName: recipientName || "Client",
    eventType,
    subject,
    status,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
}

// 1. Trigger when new high-res photo or lossless video is uploaded for assigned clients
exports.notifyClientOnNewUpload = onDocumentCreated(
  {
    document: "photos/{photoId}",
    database: DATABASE_ID,
    secrets: [sendgridApiKey],
  },
  async (event) => {
    const photo = event.data?.data();
    if (!photo) return;
    const db = getDb();
    const assignedUids = Array.isArray(photo.assignedUids) ? photo.assignedUids : [];
    if (assignedUids.length === 0) return;

    const mediaLabel = photo.mediaType === "VIDEO" ? "Lossless Video" : "High-Resolution Frame";
    for (const uid of assignedUids) {
      const userSnap = await db.collection("users").doc(uid).get();
      if (!userSnap.exists) continue;
      const user = userSnap.data();
      if (!user?.email) continue;

      const subject = `New ${mediaLabel} Ready in Your SubhaFrame Studio Vault`;
      const html = buildLuxuryHtmlEmail({
        badge: "New Delivery",
        headline: "Fresh Frames Delivered to Your Vault",
        recipientName: user.displayName || "Valued Client",
        bodyText: `Smart Subha just uploaded a new ${mediaLabel.toLowerCase()} to your private SubhaFrame Studio gallery.`,
        highlightTitle: photo.title || "Studio Delivery",
        highlightMeta: `${photo.folder || "Portraits"} • ${photo.fileSizeLabel || "Lossless Original"}`,
        ctaLabel: "Open My SubhaFrame Vault",
        ctaUrl: VAULT_URL,
      });

      await sendAndAuditEmail({
        to: user.email,
        recipientName: user.displayName || user.email,
        subject,
        html,
        eventType: "NEW_UPLOAD",
      });
    }
  }
);

// 2. Trigger when an Edit Request status transitions to RESOLVED
exports.notifyClientOnEditStatusChange = onDocumentUpdated(
  {
    document: "edit_requests/{requestId}",
    database: DATABASE_ID,
    secrets: [sendgridApiKey],
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after || before.status === after.status) return;
    if (after.status !== "RESOLVED") return;

    const db = getDb();
    const userSnap = await db.collection("users").doc(after.userId).get();
    const email = userSnap.exists ? userSnap.data()?.email : null;
    if (!email) return;

    const subject = `Your Retouched Photo "${after.photoTitle}" is Ready — Before & After Live`;
    const html = buildLuxuryHtmlEmail({
      badge: "Retouching Complete",
      headline: "Your Custom Edit Is Ready to Review",
      recipientName: after.clientName || "Valued Client",
      bodyText: "Smart Subha has completed your retouching request. Open your vault to drag the interactive Before / After comparison slider.",
      highlightTitle: after.photoTitle || "Retouched Frame",
      highlightMeta: after.adminNote || "Color graded & retouched in SubhaFrame Pro Studio",
      ctaLabel: "Compare Before & After",
      ctaUrl: VAULT_URL,
    });

    await sendAndAuditEmail({
      to: email,
      recipientName: after.clientName || email,
      subject,
      html,
      eventType: "EDIT_RESOLVED",
    });
  }
);

// 3. Trigger when a ₹5 Unlock Request is APPROVED
exports.notifyClientOnUnlockApproved = onDocumentUpdated(
  {
    document: "unlock_requests/{requestId}",
    database: DATABASE_ID,
    secrets: [sendgridApiKey],
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after || before.status === after.status) return;
    if (after.status !== "APPROVED" || !after.clientEmail) return;

    const subject = `Original Download Unlocked: "${after.photoTitle}"`;
    const html = buildLuxuryHtmlEmail({
      badge: "Download Unlocked",
      headline: "Your Lossless Original Is Ready",
      recipientName: after.clientName || "Valued Client",
      bodyText: `Your payment (₹${after.amountInr}, TXN ${after.transactionId}) has been verified. You can now download the full-resolution original file.`,
      highlightTitle: after.photoTitle || "Unlocked Frame",
      highlightMeta: "100% Lossless Original • Included in ZIP Export",
      ctaLabel: "Download Original Now",
      ctaUrl: VAULT_URL,
    });

    await sendAndAuditEmail({
      to: after.clientEmail,
      recipientName: after.clientName || after.clientEmail,
      subject,
      html,
      eventType: "UNLOCK_APPROVED",
    });
  }
);
