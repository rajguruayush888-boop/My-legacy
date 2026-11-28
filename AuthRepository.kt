package com.mylegacy.app.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class AuthRepository(private val context: Context) {
    private fun auth(): FirebaseAuth {
        check(FirebaseApp.getApps(context).isNotEmpty()) {
            "Firebase is not configured. Add app/google-services.json first."
        }
        return FirebaseAuth.getInstance()
    }

    suspend fun emailSignIn(email: String, password: String) {
        auth().signInWithEmailAndPassword(email, password).await()
    }

    suspend fun emailRegister(email: String, password: String) {
        auth().createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun googleSignIn() {
        val googleOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(context.getString(com.mylegacy.app.R.string.default_web_client_id))
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()
        val result = CredentialManager.create(context).getCredential(context, request)
        val googleCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
        auth().signInWithCredential(firebaseCredential).await()
    }
}
