
const {initializeApp} = require("firebase-admin/app");
const {getAuth} = require("firebase-admin/auth");
const {
  getFirestore,
  FieldValue,
} = require("firebase-admin/firestore");

const {setGlobalOptions} = require("firebase-functions");
const {
  onCall,
  HttpsError,
} = require("firebase-functions/v2/https");

initializeApp();

const auth = getAuth();
const db = getFirestore("default");

setGlobalOptions({
  region: "us-central1",
  maxInstances: 5,
});
/**
 * Verifica que la solicitud pertenezca a un administrador activo.
 * @param {Object} request - Solicitud de Firebase.
 * @return {Promise<string>} UID del administrador.
 */
async function verifyAdmin(request) {
  if (!request.auth) {
    throw new HttpsError(
        "unauthenticated",
        "Debes iniciar sesión para realizar esta operación.",
    );
  }

  const uid = request.auth.uid;
  const profile = await db.collection("users").doc(uid).get();

  if (!profile.exists) {
    throw new HttpsError(
        "permission-denied",
        "No se encontró tu perfil de usuario.",
    );
  }

  const data = profile.data();

  if (data.role !== "admin" || data.active === false) {
    throw new HttpsError(
        "permission-denied",
        "Solo un administrador activo puede realizar esta operación.",
    );
  }

  return uid;
}
/**
 * Comprueba que el rol solicitado sea válido.
 * @param {string} role - Rol del usuario.
 */
function validateRole(role) {
  if (!["admin", "user"].includes(role)) {
    throw new HttpsError(
        "invalid-argument",
        "El rol debe ser admin o user.",
    );
  }
}
/**
 * Evita desactivar o quitar el rol al último administrador activo.
 * @param {string} uid - UID del usuario.
 * @param {Object} currentData - Datos actuales del usuario.
 * @param {string|undefined} newRole - Nuevo rol.
 * @param {boolean|undefined} newActive - Nuevo estado.
 */
async function protectLastAdmin(uid, currentData, newRole, newActive) {
  const removingAdmin =
    currentData.role === "admin" &&
    (newRole === "user" || newActive === false);

  if (!removingAdmin) return;

  const admins = await db.collection("users")
      .where("role", "==", "admin")
      .get();

  const otherActiveAdmins = admins.docs.filter((doc) => {
    return doc.id !== uid && doc.data().active !== false;
  });

  if (otherActiveAdmins.length === 0) {
    throw new HttpsError(
        "failed-precondition",
        "No puedes quitar o desactivar al último administrador activo.",
    );
  }
}

/**
 * Crear usuario con contraseña temporal.
 */
exports.createManagedUser = onCall(async (request) => {
  const adminUid = await verifyAdmin(request);

  const {
    email,
    password,
    displayName,
    role,
  } = request.data || {};

  if (
    typeof email !== "string" ||
    typeof password !== "string" ||
    typeof displayName !== "string"
  ) {
    throw new HttpsError(
        "invalid-argument",
        "Debes proporcionar nombre, correo y contraseña.",
    );
  }

  const cleanEmail = email.trim().toLowerCase();
  const cleanName = displayName.trim();

  if (!cleanEmail || !cleanName || cleanName.length > 120) {
    throw new HttpsError(
        "invalid-argument",
        "El nombre o correo no son válidos.",
    );
  }

  if (password.length < 12 || password.length > 128) {
    throw new HttpsError(
        "invalid-argument",
        "La contraseña temporal debe tener entre 12 y 128 caracteres.",
    );
  }

  validateRole(role);

  let newUser;

  try {
    newUser = await auth.createUser({
      email: cleanEmail,
      password,
      displayName: cleanName,
      disabled: false,
    });

    await db.collection("users").doc(newUser.uid).set({
      uid: newUser.uid,
      email: cleanEmail,
      displayName: cleanName,
      role,
      active: true,
      mustChangePassword: true,
      createdAt: FieldValue.serverTimestamp(),
      createdBy: adminUid,
    });

    return {
      success: true,
      uid: newUser.uid,
      message: "Usuario creado correctamente.",
    };
  } catch (error) {
    if (newUser) {
      try {
        await auth.deleteUser(newUser.uid);
      } catch (rollbackError) {
        console.error(
            "No se pudo revertir la cuenta:",
            rollbackError.message,
        );
      }
    }

    if (error instanceof HttpsError) throw error;

    console.error("Error creando usuario:", error);

    throw new HttpsError(
        "internal",
        "No fue posible crear el usuario. Verifica el correo.",
    );
  }
});

/**
 * Modificar rol o estado del usuario.
 */
exports.updateManagedUser = onCall(async (request) => {
  const adminUid = await verifyAdmin(request);

  const {uid, role, active} = request.data || {};

  if (typeof uid !== "string" || !uid.trim()) {
    throw new HttpsError(
        "invalid-argument",
        "El identificador del usuario no es válido.",
    );
  }

  if (role === undefined && active === undefined) {
    throw new HttpsError(
        "invalid-argument",
        "No se indicó ningún cambio.",
    );
  }

  if (role !== undefined) validateRole(role);

  if (active !== undefined && typeof active !== "boolean") {
    throw new HttpsError(
        "invalid-argument",
        "El estado debe ser verdadero o falso.",
    );
  }

  if (uid === adminUid && (role === "user" || active === false)) {
    throw new HttpsError(
        "failed-precondition",
        "No puedes quitarte tu propio rol ni desactivar tu cuenta.",
    );
  }

  const userRef = db.collection("users").doc(uid);
  const userDoc = await userRef.get();

  if (!userDoc.exists) {
    throw new HttpsError("not-found", "No se encontró el usuario.");
  }

  const currentData = userDoc.data();

  await protectLastAdmin(uid, currentData, role, active);

  let previousAuthUser;

  try {
    if (active !== undefined) {
      previousAuthUser = await auth.getUser(uid);

      await auth.updateUser(uid, {
        disabled: !active,
      });
    }

    const changes = {
      updatedAt: FieldValue.serverTimestamp(),
    };

    if (role !== undefined) changes.role = role;
    if (active !== undefined) changes.active = active;

    await userRef.update(changes);

    return {
      success: true,
      message: "Usuario actualizado correctamente.",
    };
  } catch (error) {
    if (previousAuthUser) {
      try {
        await auth.updateUser(uid, {
          disabled: previousAuthUser.disabled,
        });
      } catch (rollbackError) {
        console.error(
            "No se pudo restaurar el estado de Auth:",
            rollbackError.message,
        );
      }
    }

    if (error instanceof HttpsError) throw error;

    console.error("Error actualizando usuario:", error);

    throw new HttpsError(
        "internal",
        "No fue posible actualizar el usuario.",
    );
  }
});

/**
 * Asignar contraseña temporal a un usuario existente.
 */
exports.resetManagedUserPassword = onCall(async (request) => {
  const adminUid = await verifyAdmin(request);

  const {uid, newPassword} = request.data || {};

  if (
    typeof uid !== "string" ||
    !uid.trim() ||
    typeof newPassword !== "string"
  ) {
    throw new HttpsError(
        "invalid-argument",
        "Faltan datos para restablecer la contraseña.",
    );
  }

  if (newPassword.length < 12 || newPassword.length > 128) {
    throw new HttpsError(
        "invalid-argument",
        "La contraseña debe tener entre 12 y 128 caracteres.",
    );
  }

  if (uid === adminUid) {
    throw new HttpsError(
        "failed-precondition",
        "Utiliza la recuperación de tu propia cuenta.",
    );
  }

  const userRef = db.collection("users").doc(uid);
  const profile = await userRef.get();

  if (!profile.exists) {
    throw new HttpsError("not-found", "No se encontró el usuario.");
  }

  if (profile.data().active === false) {
    throw new HttpsError(
        "failed-precondition",
        "No puedes restablecer la contraseña de una cuenta desactivada.",
    );
  }

  try {
    await auth.updateUser(uid, {
      password: newPassword,
    });

    await userRef.update({
      mustChangePassword: true,
      passwordResetAt: FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      message: "Contraseña temporal asignada correctamente.",
    };
  } catch (error) {
    console.error("Error restableciendo contraseña:", error);

    throw new HttpsError(
        "internal",
        "No fue posible restablecer la contraseña.",
    );
  }
});

/**
 * Permitir que el usuario cambie su contraseña temporal
 * por una contraseña definitiva.
 */
exports.completeTemporaryPasswordChange = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError(
        "unauthenticated",
        "Debes iniciar sesión.",
    );
  }

  const uid = request.auth.uid;
  const {newPassword} = request.data || {};

  if (typeof newPassword !== "string") {
    throw new HttpsError(
        "invalid-argument",
        "Debes proporcionar una nueva contraseña.",
    );
  }

  if (newPassword.length < 12 || newPassword.length > 128) {
    throw new HttpsError(
        "invalid-argument",
        "La contraseña debe tener entre 12 y 128 caracteres.",
    );
  }

  const userRef = db.collection("users").doc(uid);
  const profile = await userRef.get();

  if (!profile.exists) {
    throw new HttpsError(
        "not-found",
        "No se encontró tu perfil.",
    );
  }

  const data = profile.data();

  if (data.active === false) {
    throw new HttpsError(
        "permission-denied",
        "Tu cuenta está desactivada.",
    );
  }

  if (data.mustChangePassword !== true) {
    throw new HttpsError(
        "failed-precondition",
        "Tu cuenta no requiere cambio de contraseña.",
    );
  }

  try {
    await auth.updateUser(uid, {
      password: newPassword,
    });

    await userRef.update({
      mustChangePassword: false,
      passwordChangedAt: FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      message: "Tu contraseña se actualizó correctamente.",
    };
  } catch (error) {
    console.error("Error cambiando contraseña:", error);

    throw new HttpsError(
        "internal",
        "No fue posible actualizar tu contraseña.",
    );
  }
});
