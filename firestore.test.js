const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const USER_A = "artist_alice_01";
const USER_B = "buyer_bob_02";
const USER_C = "outsider_carol_03";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validTaskPayload(overrides = {}) {
  const past = ts();
  return {
    userId: USER_A,
    callsign: "GL-402",
    title: "Pre-flight hydraulic check",
    description: "Inspect primary and backup reservoir levels before pushback.",
    status: "pending",
    priority: "high",
    category: "pre_flight",
    aircraft: "N408GL",
    dueLabel: "Today 14:30Z",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validRoyaltyPayload(overrides = {}) {
  const past = ts();
  return {
    userId: USER_A,
    workTitle: "Midnight Horizon",
    artistName: "Alice Vega",
    workType: "music",
    platform: "YouTube Content ID",
    isrcCode: "USGL12600042",
    distributionUrl: "https://youtube.com/watch?v=abc123",
    royaltySplitPct: 100,
    streamsCount: 45200,
    accruedCents: 18450,
    currency: "USD",
    status: "tracking",
    claimNotes: "Registered via Ghost Line distribution panel.",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validListingPayload(overrides = {}) {
  const past = ts();
  return {
    sellerId: USER_A,
    sellerName: "Alice Vega Studio",
    title: "Sync License — Midnight Horizon",
    description: "Non-exclusive commercial sync license for social campaigns.",
    listingType: "sell",
    category: "art_license",
    priceCents: 25000,
    currency: "USD",
    licenseTerms: "12-month digital usage rights with credit.",
    proofUrl: "https://example.com/license/midnight",
    platformTag: "Instagram / TikTok",
    status: "active",
    visibility: "public",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validOrderPayload(overrides = {}) {
  const past = ts();
  return {
    listingId: "listing_1",
    listingTitle: "Sync License — Midnight Horizon",
    buyerId: USER_B,
    buyerName: "Bob Commerce Ltd",
    sellerId: USER_A,
    sellerName: "Alice Vega Studio",
    priceCents: 25000,
    currency: "USD",
    status: "requested",
    offerNote: "Ready to fund escrow verification today.",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validAdPayload(overrides = {}) {
  const past = ts();
  return {
    advertiserId: USER_B,
    advertiserName: "Bob Commerce Ltd",
    headline: "Promote Your Next Release",
    bodyCopy: "Reach verified creators and independent labels across our marketplace.",
    targetAudience: "Artists & indie brands",
    placement: "marketplace_feed",
    budgetCents: 15000,
    currency: "USD",
    ctaLabel: "View Offer",
    ctaUrl: "https://example.com/promo",
    status: "active",
    visibility: "public",
    impressionsCount: 0,
    clicksCount: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validReportPayload(overrides = {}) {
  const past = ts();
  return {
    userId: USER_A,
    subject: "Unauthorized upload on video platform",
    reportType: "copyright_infringement",
    severity: "high",
    details: "Found duplicate commercial upload without royalty attribution or ISRC credit.",
    referenceId: "USGL12600042",
    evidenceUrl: "https://example.com/evidence/1",
    status: "open",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validCommentPayload(overrides = {}) {
  const past = ts();
  return {
    authorId: USER_A,
    authorName: "Alice Vega",
    title: "Add larger accessible font option",
    body: "Members on smaller phones need a clearer readability mode for long royalty statements and tasks.",
    area: "accessibility",
    modernTag: "accessibility",
    status: "open",
    visibility: "public",
    voterUids: [USER_A],
    supportCount: 1,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validActionPayload(overrides = {}) {
  const past = ts();
  return {
    authorId: USER_A,
    authorName: "Alice Vega",
    title: "One-Tap Modern Accessibility Mode",
    summary: "Universal member need for larger readable typography and calmer card spacing across every screen.",
    area: "accessibility",
    modernTag: "accessibility",
    actionSteps: [
      "Enable comfortable text scaling across dashboards",
      "Provide calm spacing toggle inside Modernize Lab"
    ],
    basedOnCommentCount: 3,
    sourceCommentIds: ["c1", "c2"],
    status: "proposed",
    visibility: "public",
    voterUids: [USER_A],
    supportCount: 1,
    createdAt: past,
    updatedAt: past,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are blocked across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(USER_A).collection("tasks").get());
  await assertFails(unauth.collection("users").doc(USER_A).collection("royalties").get());
  await assertFails(unauth.collection("users").doc(USER_A).collection("securityReports").get());
  await assertFails(unauth.collection("marketplaceListings").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("tradeOrders").where("buyerId", "==", USER_B).get());
  await assertFails(unauth.collection("adCampaigns").where("visibility", "==", "public").where("status", "==", "active").get());
  await assertFails(unauth.collection("improvementComments").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("modernizationActions").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("users").doc(USER_A).collection("paymentAccounts").get());
  await assertFails(unauth.collection("users").doc(USER_A).get());
  await assertFails(unauth.collection("referralCodes").doc("GL-ABC123").get());
  await assertFails(unauth.collection("referralRedemptions").where("referrerId", "==", USER_A).get());
  await assertFails(unauth.collection("users").doc(USER_A).collection("referralPayouts").get());
});

test("Pilot tasks remain owner-isolated with full CRUD and validation", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const col = alice.collection("users").doc(USER_A).collection("tasks");

  await assertSucceeds(col.doc("t1").set(validTaskPayload()));
  await assertSucceeds(col.doc("t1").update({ status: "in_progress", updatedAt: ts(500) }));
  await assertFails(bob.collection("users").doc(USER_A).collection("tasks").doc("t1").get());
  await assertFails(col.doc("bad").set(validTaskPayload({ platformUrl: "javascript:alert(1)" })));
  await assertSucceeds(col.doc("t1").delete());
});

test("Artist royalties are strictly private, validate URLs/splits, and block cross-user access", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const col = alice.collection("users").doc(USER_A).collection("royalties");

  await assertSucceeds(col.get());
  await assertSucceeds(col.doc("roy_1").set(validRoyaltyPayload()));
  await assertSucceeds(col.doc("roy_1").update({ status: "claim_submitted", updatedAt: ts(600) }));
  await assertSucceeds(col.doc("roy_1").update({ lastClaimDraft: "Formal ISRC claim notice...", updatedAt: ts(300) }));

  // Negative checks
  await assertFails(bob.collection("users").doc(USER_A).collection("royalties").get());
  await assertFails(bob.collection("users").doc(USER_A).collection("royalties").doc("roy_1").get());
  await assertFails(col.doc("bad_split").set(validRoyaltyPayload({ royaltySplitPct: 120 })));
  await assertFails(col.doc("bad_url").set(validRoyaltyPayload({ distributionUrl: "data:text/html,hi" })));
  await assertFails(col.doc("neg_amt").set(validRoyaltyPayload({ accruedCents: -10 })));
  await assertFails(col.doc("ghost").set(validRoyaltyPayload({ isVerified: true })));
  // Valid royalty with audio, video, and picture attachments
  await assertSucceeds(col.doc("roy_media").set(validRoyaltyPayload({
    mediaAttachments: [
      { id: "m1", fileName: "master.mp3", mimeType: "audio/mpeg", kind: "audio", sizeBytes: 4200000, durationMs: 195000, localPath: "royalties/m1.mp3" },
      { id: "m2", fileName: "clip.mp4", mimeType: "video/mp4", kind: "video", sizeBytes: 12000000, durationMs: 30000, localPath: "royalties/m2.mp4" },
      { id: "m3", fileName: "cover.jpg", mimeType: "image/jpeg", kind: "image", sizeBytes: 350000, localPath: "royalties/m3.jpg" },
    ],
    coverThumbBase64: "abc123base64thumb",
  })));
  await assertFails(col.doc("roy_bad_kind").set(validRoyaltyPayload({
    mediaAttachments: [
      { id: "m1", fileName: "bad.exe", mimeType: "application/x-msdownload", kind: "executable", sizeBytes: 1000 },
    ],
  })));
  await assertFails(col.doc("roy_bad_url").set(validRoyaltyPayload({
    mediaAttachments: [
      { id: "m1", fileName: "x.mp3", mimeType: "audio/mpeg", kind: "audio", sizeBytes: 1000, remoteUrl: "javascript:alert(1)" },
    ],
  })));
  await assertSucceeds(col.doc("roy_1").delete());
});

test("Marketplace listings allow public authenticated reads and seller-only writes", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();

  await assertSucceeds(alice.collection("marketplaceListings").doc("listing_1").set(validListingPayload({
    mediaAttachments: [
      { id: "p1", fileName: "product_photo.jpg", mimeType: "image/jpeg", kind: "image", sizeBytes: 512000, localPath: "marketplace/p1.jpg" },
      { id: "p2", fileName: "service_demo.mp4", mimeType: "video/mp4", kind: "video", sizeBytes: 8200000, durationMs: 45000, localPath: "marketplace/p2.mp4" },
      { id: "p3", fileName: "rate_card.pdf", mimeType: "application/pdf", kind: "document", sizeBytes: 240000, localPath: "marketplace/p3.pdf" },
    ],
    coverThumbBase64: "productThumbBase64",
  })));
  await assertSucceeds(bob.collection("marketplaceListings").where("visibility", "==", "public").get());
  await assertSucceeds(bob.collection("marketplaceListings").doc("listing_1").get());

  // Seller cannot spoof someone else's sellerId
  await assertFails(bob.collection("marketplaceListings").doc("spoof").set(validListingPayload({ sellerId: USER_A })));
  // Oversized cover thumbnail rejected
  await assertFails(alice.collection("marketplaceListings").doc("huge_thumb").set(validListingPayload({
    coverThumbBase64: "a".repeat(66000),
  })));
  // Too many attachments rejected (>6)
  await assertFails(alice.collection("marketplaceListings").doc("too_many").set(validListingPayload({
    mediaAttachments: Array.from({ length: 7 }, (_, i) => ({
      id: `p${i}`, fileName: `f${i}.jpg`, mimeType: "image/jpeg", kind: "image", sizeBytes: 1000,
    })),
  })));
  // Non-seller cannot modify or delete
  await assertFails(bob.collection("marketplaceListings").doc("listing_1").update({ status: "sold", updatedAt: ts(400) }));
  await assertFails(bob.collection("marketplaceListings").doc("listing_1").delete());
  // Private listing hidden from others
  await assertSucceeds(alice.collection("marketplaceListings").doc("priv_1").set(validListingPayload({ visibility: "private" })));
  await assertFails(bob.collection("marketplaceListings").doc("priv_1").get());
  // Unfiltered list rejected by rules
  await assertFails(bob.collection("marketplaceListings").get());
});

test("Trade orders enforce dual-party access, escrow lifecycle, immutable terms, and terminal locks", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const carol = testEnv.authenticatedContext(USER_C).firestore();

  await assertSucceeds(alice.collection("marketplaceListings").doc("listing_1").set(validListingPayload()));

  // Self-dealing blocked
  await assertFails(alice.collection("tradeOrders").doc("self_ord").set(validOrderPayload({ buyerId: USER_A })));
  // Wrong sellerId blocked
  await assertFails(bob.collection("tradeOrders").doc("bad_seller").set(validOrderPayload({ sellerId: USER_C })));
  // Non-requested initial status blocked
  await assertFails(bob.collection("tradeOrders").doc("skip_ord").set(validOrderPayload({ status: "completed" })));

  // Valid order creation by buyer
  const orderRef = bob.collection("tradeOrders").doc("ord_1");
  await assertSucceeds(orderRef.set(validOrderPayload()));

  // Outsider blocked
  await assertFails(carol.collection("tradeOrders").doc("ord_1").get());
  await assertFails(carol.collection("tradeOrders").where("buyerId", "==", USER_B).get());

  // Scoped queries succeed for participants
  await assertSucceeds(bob.collection("tradeOrders").where("buyerId", "==", USER_B).get());
  await assertSucceeds(alice.collection("tradeOrders").where("sellerId", "==", USER_A).get());

  // Price tampering blocked
  await assertFails(orderRef.update({ priceCents: 100, updatedAt: ts(900) }));
  // Seller cannot mark delivered before escrow_held
  await assertFails(alice.collection("tradeOrders").doc("ord_1").update({
    status: "delivered",
    deliveryNote: "Premature delivery",
    updatedAt: ts(800),
  }));

  // Proper lifecycle: requested -> escrow_held (with MTN MoMo rail) -> delivered -> completed
  await assertSucceeds(orderRef.update({
    status: "escrow_held",
    escrowRef: "MOMO-ZM-901",
    paymentRail: "mobile_money",
    paymentProvider: "MTN MoMo",
    updatedAt: ts(700),
  }));
  await assertSucceeds(alice.collection("tradeOrders").doc("ord_1").update({
    status: "delivered",
    deliveryNote: "Delivered master stems and signed PDF license.",
    updatedAt: ts(500),
  }));
  await assertSucceeds(orderRef.update({
    status: "completed",
    updatedAt: ts(300),
  }));

  // Terminal state lock prevents post-completion changes and deletion
  await assertFails(orderRef.update({ status: "disputed", disputeReason: "Late dispute", updatedAt: ts(100) }));
  await assertFails(orderRef.delete());
});

test("Ad campaigns allow public active reads, owner edits, and +1 click increments only", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();

  await assertSucceeds(bob.collection("adCampaigns").doc("ad_1").set(validAdPayload()));
  await assertSucceeds(alice.collection("adCampaigns").where("visibility", "==", "public").where("status", "==", "active").get());

  // Alice can increment clicksCount by +1 only
  await assertSucceeds(alice.collection("adCampaigns").doc("ad_1").update({ clicksCount: 1, updatedAt: ts(600) }));
  await assertFails(alice.collection("adCampaigns").doc("ad_1").update({ clicksCount: 99, updatedAt: ts(500) }));
  await assertFails(alice.collection("adCampaigns").doc("ad_1").update({ headline: "Hacked", updatedAt: ts(400) }));
  await assertFails(alice.collection("adCampaigns").doc("ad_1").delete());

  // Owner updates and deletes
  await assertSucceeds(bob.collection("adCampaigns").doc("ad_1").update({ status: "paused", visibility: "private", updatedAt: ts(300) }));
  await assertFails(alice.collection("adCampaigns").doc("ad_1").get());
  await assertSucceeds(bob.collection("adCampaigns").doc("ad_1").delete());
});

test("Security reports are owner-isolated and must start open", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const col = alice.collection("users").doc(USER_A).collection("securityReports");

  await assertFails(col.doc("bad_status").set(validReportPayload({ status: "resolved" })));
  await assertSucceeds(col.doc("rep_1").set(validReportPayload()));
  await assertFails(bob.collection("users").doc(USER_A).collection("securityReports").get());
  await assertFails(col.doc("rep_1").update({ reportType: "account_security", updatedAt: ts(300) }));
  await assertSucceeds(col.doc("rep_1").update({ status: "under_review", updatedAt: ts(200) }));
});

test("Improvement comments enforce public query, author ownership, and tamper-proof 1-member-1-vote", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const colA = alice.collection("improvementComments");
  const colB = bob.collection("improvementComments");

  // Initial vote spoofing blocked
  await assertFails(colA.doc("spoof_votes").set(validCommentPayload({ voterUids: [USER_A, USER_B], supportCount: 2 })));
  // Non-open initial status blocked
  await assertFails(colA.doc("skip_status").set(validCommentPayload({ status: "implemented" })));
  // Valid create
  await assertSucceeds(colA.doc("c1").set(validCommentPayload()));
  // Unfiltered list blocked, public query allowed
  await assertFails(colB.get());
  await assertSucceeds(colB.where("visibility", "==", "public").get());
  // Bob cannot edit Alice's comment text or delete it
  await assertFails(colB.doc("c1").update({ title: "Hijacked", updatedAt: ts(500) }));
  await assertFails(colB.doc("c1").delete());
  // Bob cannot stuff multiple votes or spoof Carol's UID
  await assertFails(colB.doc("c1").update({ voterUids: [USER_A, USER_C], supportCount: 2, updatedAt: ts(500) }));
  await assertFails(colB.doc("c1").update({ voterUids: [USER_A, USER_B], supportCount: 9, updatedAt: ts(500) }));
  // Bob upvotes (+1 own UID) and removes vote (-1 own UID)
  await assertSucceeds(colB.doc("c1").update({ voterUids: [USER_A, USER_B], supportCount: 2, updatedAt: ts(400) }));
  await assertSucceeds(colB.doc("c1").update({ voterUids: [USER_A], supportCount: 1, updatedAt: ts(300) }));
  // Alice edits status and deletes
  await assertSucceeds(colA.doc("c1").update({ status: "prioritized", improvementNote: "Queued for next release.", updatedAt: ts(200) }));
  await assertSucceeds(colA.doc("c1").delete());
});

test("Modernization actions enforce public read, initial proposed state, and 1-member-1-vote", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const colA = alice.collection("modernizationActions");
  const colB = bob.collection("modernizationActions");

  await assertFails(colA.doc("bad").set(validActionPayload({ status: "implemented" })));
  await assertSucceeds(colA.doc("act_1").set(validActionPayload()));
  await assertSucceeds(colB.where("visibility", "==", "public").get());
  await assertSucceeds(colB.doc("act_1").update({ voterUids: [USER_A, USER_B], supportCount: 2, updatedAt: ts(400) }));
  await assertFails(colB.doc("act_1").update({ status: "adopted", updatedAt: ts(300) }));
  await assertFails(colB.doc("act_1").delete());
  await assertSucceeds(colA.doc("act_1").update({ status: "adopted", updatedAt: ts(200) }));
  await assertSucceeds(colA.doc("act_1").delete());
});

test("Payment accounts are owner-isolated and block raw 13+ digit card numbers", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const colA = alice.collection("users").doc(USER_A).collection("paymentAccounts");
  const past = ts();

  await assertSucceeds(colA.doc("momo_1").set({
    userId: USER_A,
    rail: "mobile_money",
    provider: "MTN MoMo",
    accountHolder: "Alice Vega",
    maskedRef: "096••••412",
    currency: "ZMW",
    countryLabel: "Zambia",
    preferredAccount: true,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(colA.doc("airtel_1").set({
    userId: USER_A,
    rail: "mobile_money",
    provider: "Airtel Money",
    accountHolder: "Alice Vega",
    maskedRef: "097••••810",
    currency: "ZMW",
    preferredAccount: false,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(colA.doc("zamtel_1").set({
    userId: USER_A,
    rail: "mobile_money",
    provider: "Zamtel Kwacha",
    accountHolder: "Alice Vega",
    maskedRef: "095••••209",
    currency: "ZMW",
    preferredAccount: false,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(colA.doc("bank_1").set({
    userId: USER_A,
    rail: "bank_transfer",
    provider: "Zanaco",
    accountHolder: "Alice Vega",
    maskedRef: "•••• 7842",
    currency: "ZMW",
    preferredAccount: false,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(colA.doc("card_1").set({
    userId: USER_A,
    rail: "card",
    provider: "Visa",
    accountHolder: "Alice Vega",
    maskedRef: "•••• 4242",
    currency: "USD",
    preferredAccount: false,
    createdAt: past,
    updatedAt: past,
  }));
  // Raw 16-digit PAN MUST be rejected
  await assertFails(colA.doc("raw_pan").set({
    userId: USER_A,
    rail: "card",
    provider: "Visa",
    accountHolder: "Alice Vega",
    maskedRef: "4242424242424242",
    currency: "USD",
    preferredAccount: false,
    createdAt: past,
    updatedAt: past,
  }));
  // Cross-user access blocked
  await assertFails(bob.collection("users").doc(USER_A).collection("paymentAccounts").get());
  await assertFails(bob.collection("users").doc(USER_A).collection("paymentAccounts").doc("momo_1").get());
  await assertSucceeds(colA.doc("card_1").delete());
});

test("Member profiles identify returning members safely with owner-only access", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const docA = alice.collection("users").doc(USER_A);
  const past = ts();

  // Must start loginCount at 1
  await assertFails(docA.set({
    userId: USER_A,
    displayName: "Alice Vega",
    loginCount: 5,
    firstLoginAt: past,
    lastLoginAt: past,
    createdAt: past,
    updatedAt: past,
  }));

  // Valid first login
  await assertSucceeds(docA.set({
    userId: USER_A,
    displayName: "Alice Vega",
    loginCount: 1,
    firstLoginAt: past,
    lastLoginAt: past,
    createdAt: past,
    updatedAt: past,
  }));

  // Returning member increments by +1
  await assertSucceeds(docA.update({
    displayName: "Alice Vega",
    loginCount: 2,
    lastLoginAt: ts(500),
    updatedAt: ts(500),
  }));

  // Jumping loginCount or changing firstLoginAt blocked
  await assertFails(docA.update({ loginCount: 99, updatedAt: ts(200) }));
  await assertFails(docA.update({ firstLoginAt: ts(200), updatedAt: ts(200) }));

  // Cross-user read & listing all members strictly blocked
  await assertFails(bob.collection("users").doc(USER_A).get());
  await assertFails(bob.collection("users").get());
  await assertFails(docA.delete());
});

test("Referral codes require 5 unique invitees who accessed the app to unlock a K10 pending payout claim", async () => {
  const alice = testEnv.authenticatedContext(USER_A).firestore();
  const bob = testEnv.authenticatedContext(USER_B).firestore();
  const carol = testEnv.authenticatedContext(USER_C).firestore();
  const invitees = ["inv_user_01", "inv_user_02", "inv_user_03", "inv_user_04", "inv_user_05"];
  const code = "GL-AL1CE1";
  const past = ts();

  // Alice creates her unique share code
  await assertSucceeds(alice.collection("referralCodes").doc(code).set({
    code,
    userId: USER_A,
    displayName: "Alice Vega",
    createdAt: past,
    updatedAt: past,
  }));

  // Self-referral MUST be blocked
  await assertFails(alice.collection("referralRedemptions").doc(USER_A).set({
    inviteeUid: USER_A,
    inviteeName: "Alice Self",
    referrerId: USER_A,
    code,
    appAccessed: false,
    createdAt: past,
  }));

  // Wrong referrer spoofing MUST be blocked
  await assertFails(bob.collection("referralRedemptions").doc(USER_B).set({
    inviteeUid: USER_B,
    inviteeName: "Bob",
    referrerId: USER_C,
    code,
    appAccessed: false,
    createdAt: past,
  }));

  // Marking appAccessed=true WITHOUT a MemberProfile MUST be blocked
  const firstInvCtx = testEnv.authenticatedContext(invitees[0]).firestore();
  await assertFails(firstInvCtx.collection("referralRedemptions").doc(invitees[0]).set({
    inviteeUid: invitees[0],
    inviteeName: "Friend inv_user_01",
    referrerId: USER_A,
    code,
    appAccessed: true,
    appAccessedAt: past,
    createdAt: past,
  }));

  // 5 unique friends receive/register Alice's code (pending app access)
  for (const invUid of invitees) {
    const ctx = testEnv.authenticatedContext(invUid).firestore();
    await assertSucceeds(ctx.collection("referralRedemptions").doc(invUid).set({
      inviteeUid: invUid,
      inviteeName: `Friend ${invUid}`,
      referrerId: USER_A,
      code,
      appAccessed: false,
      createdAt: past,
    }));
  }

  // Attempting to confirm appAccessed=true before MemberProfile exists MUST fail
  await assertFails(firstInvCtx.collection("referralRedemptions").doc(invitees[0]).update({
    appAccessed: true,
    appAccessedAt: ts(200),
  }));

  // Even with 5 redemptions registered, K10 claim MUST fail before invitees access the app
  await assertFails(alice.collection("users").doc(USER_A).collection("referralPayouts").doc("claim_unaccessed").set({
    userId: USER_A,
    code,
    inviteeUids: invitees,
    rewardCents: 1000,
    currency: "ZMW",
    payoutRail: "mobile_money",
    payoutProvider: "MTN MoMo",
    accountHolder: "Alice Vega",
    maskedRef: "096••••412",
    status: "pending_review",
    claimRef: "GLK10-000",
    createdAt: past,
    updatedAt: past,
  }));

  // First 4 invitees access the app (create MemberProfile + confirm appAccessed)
  for (let i = 0; i < 4; i++) {
    const invUid = invitees[i];
    const ctx = testEnv.authenticatedContext(invUid).firestore();
    await assertSucceeds(ctx.collection("users").doc(invUid).set({
      userId: invUid,
      displayName: `Friend ${invUid}`,
      loginCount: 1,
      firstLoginAt: past,
      lastLoginAt: past,
      createdAt: past,
      updatedAt: past,
    }));
    await assertSucceeds(ctx.collection("referralRedemptions").doc(invUid).update({
      appAccessed: true,
      appAccessedAt: ts(200),
    }));
  }

  // Reverting appAccessed back to false MUST fail (one-way lock)
  await assertFails(firstInvCtx.collection("referralRedemptions").doc(invitees[0]).update({
    appAccessed: false,
    appAccessedAt: ts(100),
  }));

  // Duplicate redemption attempt by same invitee MUST fail
  await assertFails(firstInvCtx.collection("referralRedemptions").doc(invitees[0]).set({
    inviteeUid: invitees[0],
    inviteeName: "Duplicate",
    referrerId: USER_A,
    code,
    appAccessed: true,
    appAccessedAt: past,
    createdAt: past,
  }));

  // Claim with only 4 accessed + 1 pending access MUST fail
  await assertFails(alice.collection("users").doc(USER_A).collection("referralPayouts").doc("claim_4of5").set({
    userId: USER_A,
    code,
    inviteeUids: invitees,
    rewardCents: 1000,
    currency: "ZMW",
    payoutRail: "mobile_money",
    payoutProvider: "MTN MoMo",
    accountHolder: "Alice Vega",
    maskedRef: "096••••412",
    status: "pending_review",
    claimRef: "GLK10-001",
    createdAt: past,
    updatedAt: past,
  }));

  // 5th invitee accesses the app and confirms access
  const fifthCtx = testEnv.authenticatedContext(invitees[4]).firestore();
  await assertSucceeds(fifthCtx.collection("users").doc(invitees[4]).set({
    userId: invitees[4],
    displayName: `Friend ${invitees[4]}`,
    loginCount: 1,
    firstLoginAt: past,
    lastLoginAt: past,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(fifthCtx.collection("referralRedemptions").doc(invitees[4]).update({
    appAccessed: true,
    appAccessedAt: ts(200),
  }));

  // Self-marking 'paid' or inflating rewardCents MUST fail
  await assertFails(alice.collection("users").doc(USER_A).collection("referralPayouts").doc("claim_bad_amt").set({
    userId: USER_A,
    code,
    inviteeUids: invitees,
    rewardCents: 50000,
    currency: "ZMW",
    payoutRail: "mobile_money",
    payoutProvider: "MTN MoMo",
    accountHolder: "Alice Vega",
    maskedRef: "096••••412",
    status: "paid",
    claimRef: "GLK10-002",
    createdAt: past,
    updatedAt: past,
  }));

  // Valid K10.00 Mobile Money payout claim with 5 distinct invitees who accessed the app succeeds!
  await assertSucceeds(alice.collection("users").doc(USER_A).collection("referralPayouts").doc("claim_k10_1").set({
    userId: USER_A,
    code,
    inviteeUids: invitees,
    rewardCents: 1000,
    currency: "ZMW",
    payoutRail: "mobile_money",
    payoutProvider: "MTN MoMo",
    accountHolder: "Alice Vega",
    maskedRef: "096••••412",
    status: "pending_review",
    claimRef: "GLK10-003",
    createdAt: past,
    updatedAt: past,
  }));

  // Outsider cannot read Alice's payout claim
  await assertFails(carol.collection("users").doc(USER_A).collection("referralPayouts").get());
  // Alice cannot self-update claim to 'paid'
  await assertFails(alice.collection("users").doc(USER_A).collection("referralPayouts").doc("claim_k10_1").update({
    status: "paid",
    updatedAt: ts(500),
  }));
});

test("Publisher metrics, revenue config, and masked payout vault are strictly hidden from non-publishers", async () => {
  const pubCtx = testEnv.authenticatedContext("pub_uid", {
    email: "enockchola79@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedPubCtx = testEnv.authenticatedContext("pub_unverified", {
    email: "enockchola79@gmail.com",
    email_verified: false,
  }).firestore();
  const alice = testEnv.authenticatedContext(USER_A, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(USER_B, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const past = ts();

  // Member records own unique install & initial session (starts free)
  await assertSucceeds(alice.collection("publisherMetrics").doc(USER_A).set({
    userId: USER_A,
    installRecorded: true,
    appAccessed: true,
    sessionsCount: 1,
    totalTimeSeconds: 120,
    subscriptionTier: "free",
    lastActiveAt: past,
    createdAt: past,
    updatedAt: past,
  }));

  // Member updates own session count and foreground duration
  await assertSucceeds(alice.collection("publisherMetrics").doc(USER_A).update({
    appAccessed: true,
    sessionsCount: 2,
    totalTimeSeconds: 420,
    lastActiveAt: ts(200),
    updatedAt: ts(200),
  }));

  // Member CANNOT self-upgrade subscriptionTier or spike duration
  await assertFails(alice.collection("publisherMetrics").doc(USER_A).update({
    subscriptionTier: "pro",
    updatedAt: ts(100),
  }));
  await assertFails(alice.collection("publisherMetrics").doc(USER_A).update({
    totalTimeSeconds: 999999,
    updatedAt: ts(100),
  }));

  // Regular members CANNOT list all metrics or read another member's metrics
  await assertFails(alice.collection("publisherMetrics").get());
  await assertFails(bob.collection("publisherMetrics").doc(USER_A).get());

  // Unverified email CANNOT access publisher vault or list metrics
  await assertFails(unverifiedPubCtx.collection("publisherMetrics").get());
  await assertFails(unverifiedPubCtx.collection("publisherVault").doc("config").get());

  // Verified publisher CAN list all metrics & configure monetization rates
  await assertSucceeds(pubCtx.collection("publisherMetrics").get());
  await assertSucceeds(pubCtx.collection("publisherVault").doc("config").set({
    downloadRateCents: 100,
    subscriptionMonthlyCents: 2500,
    hourlyEngagementRateCents: 50,
    currency: "ZMW",
    playBillingStatus: "Pending Play Console setup",
    adNetworkStatus: "Pending AdMob setup",
    updatedAt: past,
  }));

  // Verified publisher CAN save masked payout references
  await assertSucceeds(pubCtx.collection("publisherPayoutAccounts").doc("pub_airtel_1").set({
    rail: "mobile_money",
    provider: "Airtel Money",
    accountHolder: "Ghost Line Publisher",
    maskedRef: "099••••000",
    notes: "Primary Airtel payout",
    createdAt: past,
    updatedAt: past,
  }));

  // Raw 16-digit card numbers (dummy test PAN) MUST be blocked even for publisher
  await assertFails(pubCtx.collection("publisherPayoutAccounts").doc("pub_card_bad").set({
    rail: "card",
    provider: "Airtel Pay Card",
    accountHolder: "Ghost Line Publisher",
    maskedRef: "4111111111111111",
    createdAt: past,
    updatedAt: past,
  }));

  // Regular members CANNOT read/write publisher vault or payout accounts
  await assertFails(alice.collection("publisherVault").doc("config").get());
  await assertFails(alice.collection("publisherPayoutAccounts").get());
  await assertFails(bob.collection("publisherVault").doc("config").set({
    downloadRateCents: 0,
    subscriptionMonthlyCents: 0,
    hourlyEngagementRateCents: 0,
    currency: "ZMW",
    updatedAt: past,
  }));
});

