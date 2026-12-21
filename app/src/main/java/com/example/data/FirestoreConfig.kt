package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

/**
 * Returns the named Firestore instance configured with persistent on-device cache
 * so Ghost Line stays active when downloaded on a phone even while offline,
 * automatically syncing changes once connectivity returns.
 */
fun getPersistentFirestore(context: Context): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    runCatching {
        db.firestoreSettings = firestoreSettings {
            setLocalCacheSettings(
                persistentCacheSettings {
                    // Persistent local SQLite cache enabled for seamless offline & online use
                }
            )
        }
    }
    return db
}
