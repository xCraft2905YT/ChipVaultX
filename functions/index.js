const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

function assertPositiveInteger(amount) {
  if (typeof amount !== "number" || !Number.isInteger(amount) || amount <= 0) {
    throw new HttpsError(
      "invalid-argument",
      "Transaction amount must be a positive integer."
    );
  }
  return amount;
}

function assertValidType(type) {
  if (type !== "CREDIT" && type !== "DEBIT") {
    throw new HttpsError(
      "invalid-argument",
      "Transaction type must be CREDIT or DEBIT."
    );
  }
  return type;
}

function isAdminToken(auth) {
  if (!auth || !auth.token) return false;
  return auth.token.admin === true || auth.token.role === "admin";
}

/**
 * Callable function for players to add or deduct chips from their OWN account only.
 * The player UID is derived strictly from request.auth.uid (never client-supplied).
 */
exports.processChipTransaction = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }

  const uid = request.auth.uid;
  const amount = assertPositiveInteger(request.data?.amount);
  const type = assertValidType(request.data?.type);
  const rawDescription = typeof request.data?.description === "string"
    ? request.data.description.trim()
    : "";
  const description = rawDescription.length > 0
    ? rawDescription.slice(0, 200)
    : (type === "CREDIT" ? "Chip credit" : "Chip debit");

  const userRef = db.collection("users").doc(uid);
  const txRef = db.collection("transactions").doc();

  await db.runTransaction(async (t) => {
    const userSnap = await t.get(userRef);
    if (!userSnap.exists) {
      throw new HttpsError("not-found", "Player profile not found.");
    }

    const user = userSnap.data();
    if (user.isArchived === true || user.isActive === false) {
      throw new HttpsError(
        "failed-precondition",
        "Inactive or archived accounts cannot perform chip transactions."
      );
    }

    const currentBalance = Number(user.balance || 0);
    const totalCredits = Number(user.totalCredits || 0);
    const totalDebits = Number(user.totalDebits || 0);

    let newBalance = currentBalance;
    let newCredits = totalCredits;
    let newDebits = totalDebits;

    if (type === "CREDIT") {
      newBalance = currentBalance + amount;
      newCredits = totalCredits + amount;
    } else {
      if (amount > currentBalance) {
        throw new HttpsError(
          "failed-precondition",
          `Insufficient balance. Available: ${currentBalance} chips.`
        );
      }
      newBalance = currentBalance - amount;
      newDebits = totalDebits + amount;
    }

    t.update(userRef, {
      balance: newBalance,
      totalCredits: newCredits,
      totalDebits: newDebits,
    });

    t.set(txRef, {
      transactionId: txRef.id,
      playerId: uid,
      playerUsername: user.username || "Player",
      amount,
      type,
      description,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
      createdBy: user.username || uid,
      status: "COMPLETED",
      transactionStatus: "COMPLETED",
    });
  });

  return { transactionId: txRef.id, status: "COMPLETED" };
});

/**
 * Callable function for verified administrators to perform audited balance adjustments.
 * Logs type = 'ADMIN_ADJUSTMENT' and keeps balance/credits/debits strictly atomic.
 */
exports.adminAdjustBalance = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  if (!isAdminToken(request.auth)) {
    throw new HttpsError("permission-denied", "Administrator privileges required.");
  }

  const targetUid = request.data?.targetUid;
  if (typeof targetUid !== "string" || targetUid.trim().length === 0) {
    throw new HttpsError("invalid-argument", "targetUid is required.");
  }

  const amount = assertPositiveInteger(request.data?.amount);
  const direction = assertValidType(request.data?.type);
  const rawDescription = typeof request.data?.description === "string"
    ? request.data.description.trim()
    : "";
  const description = rawDescription.length > 0
    ? rawDescription.slice(0, 200)
    : (direction === "CREDIT" ? "Admin credit adjustment" : "Admin debit adjustment");

  const userRef = db.collection("users").doc(targetUid);
  const txRef = db.collection("transactions").doc();

  await db.runTransaction(async (t) => {
    const userSnap = await t.get(userRef);
    if (!userSnap.exists) {
      throw new HttpsError("not-found", "Target player profile not found.");
    }

    const user = userSnap.data();
    const currentBalance = Number(user.balance || 0);
    const totalCredits = Number(user.totalCredits || 0);
    const totalDebits = Number(user.totalDebits || 0);

    let newBalance = currentBalance;
    let newCredits = totalCredits;
    let newDebits = totalDebits;

    if (direction === "CREDIT") {
      newBalance = currentBalance + amount;
      newCredits = totalCredits + amount;
    } else {
      if (amount > currentBalance) {
        throw new HttpsError(
          "failed-precondition",
          `Insufficient balance. Available: ${currentBalance} chips.`
        );
      }
      newBalance = currentBalance - amount;
      newDebits = totalDebits + amount;
    }

    t.update(userRef, {
      balance: newBalance,
      totalCredits: newCredits,
      totalDebits: newDebits,
    });

    t.set(txRef, {
      transactionId: txRef.id,
      playerId: targetUid,
      playerUsername: user.username || "Player",
      amount,
      type: "ADMIN_ADJUSTMENT",
      direction,
      description,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
      createdBy: "Admin",
      status: "COMPLETED",
      transactionStatus: "COMPLETED",
    });
  });

  return { transactionId: txRef.id, status: "COMPLETED" };
});

/**
 * Callable function for verified administrators to archive or restore player accounts.
 */
exports.adminSetArchived = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  if (!isAdminToken(request.auth)) {
    throw new HttpsError("permission-denied", "Administrator privileges required.");
  }

  const targetUid = request.data?.targetUid;
  const archived = request.data?.archived;
  if (typeof targetUid !== "string" || targetUid.trim().length === 0) {
    throw new HttpsError("invalid-argument", "targetUid is required.");
  }
  if (typeof archived !== "boolean") {
    throw new HttpsError("invalid-argument", "archived boolean is required.");
  }

  const userRef = db.collection("users").doc(targetUid);
  const snap = await userRef.get();
  if (!snap.exists) {
    throw new HttpsError("not-found", "Target player profile not found.");
  }

  await userRef.update({
    isArchived: archived,
    isActive: !archived,
  });
  return { status: "UPDATED", archived, isActive: !archived };
});
