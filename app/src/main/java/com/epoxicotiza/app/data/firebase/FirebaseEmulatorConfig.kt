
package com.epoxicotiza.app.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

object FirebaseEmulatorConfig {

    // COVERCRETE utilizará Firebase en producción por defecto.
    private const val USE_FIREBASE_EMULATORS = false

    fun configure() {

        if (!USE_FIREBASE_EMULATORS) return

        FirebaseAuth.getInstance()
            .useEmulator("127.0.0.1", 9099)

        FirebaseFirestore.getInstance("default")
            .useEmulator("127.0.0.1", 8080)

        FirebaseFunctions.getInstance("us-central1")
            .useEmulator("127.0.0.1", 5001)
    }
}
