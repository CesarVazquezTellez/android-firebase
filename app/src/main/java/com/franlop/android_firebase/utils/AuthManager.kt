package com.franlop.android_firebase.utils

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class AuthRes<out T>{
    data class Success<T>(val data: T): AuthRes<T>()
    data class Error(val errorMessage: String): AuthRes<Nothing>()
}

class AuthManager(private val context: Context) {
    private val auth: FirebaseAuth by lazy { Firebase.auth }

    private val credentialManager: CredentialManager by lazy { CredentialManager.create(context) }

    suspend fun signInAnonymously(): AuthRes<FirebaseUser>{
        return try {
            val result = auth.signInAnonymously().await()
            AuthRes.Success(result.user ?: throw Exception("Error al iniciar sesión"))
        } catch (e: Exception){
            AuthRes.Error(e.message ?: "Error al iniciar sesión")
        }
    }

    suspend fun createUserWithEmailAndPassword(email: String, password: String): AuthRes<FirebaseUser?>{
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            AuthRes.Success(authResult.user)
        } catch (e: Exception) {
            AuthRes.Error(e.message ?: "Error al crear el usuario")
        }
    }

    suspend fun signInWithEmailAndPassword(email: String, password: String): AuthRes<FirebaseUser?> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            AuthRes.Success(authResult.user)
        } catch (e: Exception) {
            AuthRes.Error(e.message ?: "Error al iniciar sesión")
        }
    }

    suspend fun resetPassword(email: String): AuthRes<Unit>{
        return try {
            auth.sendPasswordResetEmail(email).await()
            AuthRes.Success(Unit)
        } catch (e: Exception) {
            AuthRes.Error(e.message ?: "Error al restablecer la contraseña")
        }
    }

    /**
     * Inicio de sesión con Google usando Credential Manager.
     * En el video se usa GoogleSignInClient, pero esa API fue retirada; este es su reemplazo.
     * [activityContext] debe ser el contexto de la Activity, porque se muestra la ventana de cuentas.
     */
    suspend fun signInWithGoogle(activityContext: Context): AuthRes<FirebaseUser> {
        val webClientId = getWebClientId()
            ?: return AuthRes.Error(
                "Falta default_web_client_id: habilita Google en Firebase Authentication " +
                    "y vuelve a descargar google-services.json"
            )
        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
                .build()
            val credential = credentialManager.getCredential(activityContext, request).credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                signInWithGoogleCredential(idToken)
            } else {
                AuthRes.Error("La credencial recibida no es de Google")
            }
        } catch (e: GetCredentialCancellationException) {
            AuthRes.Error("Inicio de sesión cancelado")
        } catch (e: Exception) {
            AuthRes.Error(e.message ?: "Error al iniciar sesión con Google")
        }
    }

    private suspend fun signInWithGoogleCredential(idToken: String): AuthRes<FirebaseUser> {
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(firebaseCredential).await()
        return result.user?.let { AuthRes.Success(it) }
            ?: AuthRes.Error("Error al iniciar sesión con Google")
    }

    // El plugin google-services genera este string a partir de google-services.json,
    // pero solo cuando el proveedor de Google ya está habilitado en la consola.
    // Se busca por nombre para que el proyecto compile aunque todavía no exista.
    private fun getWebClientId(): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id", "string", context.packageName
        )
        return if (resId != 0) context.getString(resId) else null
    }

    fun signOut() {
        auth.signOut()
        // Olvida la cuenta de Google elegida, para que la próxima vez se pueda escoger otra
        CoroutineScope(Dispatchers.Main).launch {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        }
    }

    fun getCurrentUser(): FirebaseUser? {
        return auth.currentUser
    }
}
