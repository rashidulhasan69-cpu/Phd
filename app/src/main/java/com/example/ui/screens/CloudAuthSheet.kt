package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.AppNotification
import com.example.ui.components.ProvenanceBadge
import com.example.ui.theme.LocalIntelColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun CloudSyncDialog(
    state: WorkspaceUiState,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Optional Cloud Sync (Firestore)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Your workspace always saves locally on device. Sign in with Google to optionally back up and sync via Firebase Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (currentUser == null) {
                    Button(
                        enabled = !isLoading,
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                authError = "Activity context unavailable."
                                return@Button
                            }
                            val clientId = try {
                                context.getString(R.string.default_web_client_id)
                            } catch (_: Exception) {
                                authError = "Google Sign-In Web Client ID missing."
                                return@Button
                            }
                            isLoading = true
                            authError = null
                            val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                            scope.launch {
                                try {
                                    val cred = credentialManager.getCredential(activity, request).credential
                                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                                        isLoading = false
                                        vm.showToast("Signed in with Google")
                                    } else {
                                        isLoading = false
                                        authError = "Unexpected credential type."
                                    }
                                } catch (e: GetCredentialCancellationException) {
                                    Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
                                    isLoading = false
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.e("Auth", "Google Sign-In failed", e)
                                    isLoading = false
                                    authError = e.localizedMessage ?: "Sign-in failed."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Sign in with Google")
                    }
                    authError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = LocalIntelColors.current.danger)
                    }
                } else {
                    Text("Signed in as: ${currentUser?.email ?: currentUser?.uid}", style = MaterialTheme.typography.titleSmall, color = LocalIntelColors.current.live)
                    Text("Status: ${state.cloudSyncStatus}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.pushToCloud() }, enabled = !state.isSyncingCloud, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.CloudUpload, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Push")
                        }
                        OutlinedButton(onClick = { vm.pullFromCloud() }, enabled = !state.isSyncingCloud, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.CloudDownload, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Pull")
                        }
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                withContext(NonCancellable) {
                                    runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                                    Firebase.auth.signOut()
                                }
                                vm.showToast("Signed out")
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Logout, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Sign Out")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                Text("Alerts & Notifications")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (notifications.isEmpty()) {
                    Text("No alerts right now.", style = MaterialTheme.typography.bodySmall)
                } else {
                    notifications.forEachIndexed { idx, n ->
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                ProvenanceBadge(n.provenance)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(n.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(n.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (idx < notifications.lastIndex) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
