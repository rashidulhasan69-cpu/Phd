package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

class LocalWorkspaceStore(private val context: Context) {
    private val file: File
        get() = File(context.filesDir, "phd_intel_workspace.json")

    private val prefs by lazy {
        context.getSharedPreferences("phd_intel_prefs", Context.MODE_PRIVATE)
    }

    fun readWorkspaceJson(): String? {
        return try {
            if (file.exists()) file.readText() else null
        } catch (e: Exception) {
            Log.e("LocalStore", "Failed to read workspace file", e)
            null
        }
    }

    fun writeWorkspaceJson(json: String) {
        try {
            file.writeText(json)
        } catch (e: Exception) {
            Log.e("LocalStore", "Failed to persist workspace file", e)
        }
    }

    fun clearWorkspace() {
        try {
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            Log.e("LocalStore", "Failed to clear workspace file", e)
        }
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)
    fun setDarkTheme(dark: Boolean) { prefs.edit().putBoolean("dark_theme", dark).apply() }

    fun isSampleDataOn(): Boolean = prefs.getBoolean("sample_data", true)
    fun setSampleDataOn(on: Boolean) { prefs.edit().putBoolean("sample_data", on).apply() }
}

class CloudSyncRepository(private val context: Context) {
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before syncing to the cloud.")
    }

    suspend fun pushWorkspace(
        payloadJson: String,
        pipelineCount: Int,
        shortlistCount: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var path = "users/unauthenticated/workspaces/primary"
        try {
            val uid = requireUserId()
            require(payloadJson.length in 2..900_000) {
                "Workspace snapshot exceeds 900KB cloud limit."
            }
            val docRef = db.collection("users").document(uid)
                .collection("workspaces").document("primary")
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "schemaVersion" to 1L,
                        "payloadJson" to payloadJson,
                        "pipelineCount" to pipelineCount.toLong(),
                        "shortlistCount" to shortlistCount.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "schemaVersion" to 1L,
                        "payloadJson" to payloadJson,
                        "pipelineCount" to pipelineCount.toLong(),
                        "shortlistCount" to shortlistCount.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pullWorkspace(): Result<String?> = withContext(Dispatchers.IO) {
        var path = "users/unauthenticated/workspaces/primary"
        try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("workspaces").document("primary")
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) return@withContext Result.success(null)
            Result.success(snap.getString("payloadJson"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
