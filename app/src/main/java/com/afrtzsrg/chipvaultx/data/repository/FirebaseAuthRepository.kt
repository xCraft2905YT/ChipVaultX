package com.afrtzsrg.chipvaultx.data.repository

import com.afrtzsrg.chipvaultx.data.remote.FirestoreManager
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.AuthState
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import com.afrtzsrg.chipvaultx.domain.model.DEFAULT_PLAYER_ROLE
import com.afrtzsrg.chipvaultx.domain.usecase.AuthValidation
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val onBeforeSignOut: () -> Unit = {}
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    // Prevents authStateListener from checking users/{uid} before registerAccount finishes writing it.
    @Volatile
    private var isRegistering: Boolean = false

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (isRegistering) return@AuthStateListener
        val user = firebaseAuth.currentUser
        if (user == null) {
            onBeforeSignOut()
            _authState.value = AuthState.Unauthenticated
        } else {
            scope.launch {
                _authState.value = resolveAuthState(user)
            }
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String
    ): AppResult<AuthUserSession> {
        val cleanEmail = email.trim()
        AuthValidation.validateEmail(cleanEmail)?.let { return AppResult.Error(it) }
        if (password.isEmpty()) return AppResult.Error("Password is required.")

        return try {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return AppResult.Error("Authentication failed. Please try again.")
            val resolved = resolveAuthState(user)
            _authState.value = resolved
            when (resolved) {
                is AuthState.Authenticated -> AppResult.Success(resolved.session)
                is AuthState.MissingProfile -> AppResult.Error(resolved.message)
                AuthState.Unauthenticated, AuthState.Loading ->
                    AppResult.Error("Authentication failed. Please try again.")
            }
        } catch (e: Exception) {
            AppResult.Error(mapAuthException(e))
        }
    }

    override suspend fun registerAccount(
        username: String,
        email: String,
        password: String
    ): AppResult<AuthUserSession> {
        val cleanUsername = username.trim()
        val usernameLower = cleanUsername.lowercase()
        val cleanEmail = email.trim()

        AuthValidation.validateUsername(cleanUsername)?.let { return AppResult.Error(it) }
        AuthValidation.validateEmail(cleanEmail)?.let { return AppResult.Error(it) }
        AuthValidation.validatePassword(password)?.let { return AppResult.Error(it) }

        // Pre-check username availability before creating Auth account
        try {
            val existingUsername = firestore.collection(FirestoreManager.COLLECTION_USERNAMES)
                .document(usernameLower)
                .get()
                .await()
            if (existingUsername.exists()) {
                return AppResult.Error("Username '@$cleanUsername' is already taken.")
            }
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return AppResult.Error(mapFirestoreException(e))
            }
        } catch (e: Exception) {
            return AppResult.Error(mapAuthException(e))
        }

        var createdUser: FirebaseUser? = null
        isRegistering = true
        return try {
            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = authResult.user
                ?: return AppResult.Error("Account creation failed. Please try again.")
            createdUser = user

            // Atomically reserve unique username + create public profile + private email doc
            firestore.runTransaction { tx ->
                val usernameRef = firestore
                    .collection(FirestoreManager.COLLECTION_USERNAMES)
                    .document(usernameLower)
                val usernameSnap = tx.get(usernameRef)
                if (usernameSnap.exists()) {
                    throw IllegalStateException("Username '@$cleanUsername' is already taken.")
                }

                val userRef = firestore
                    .collection(FirestoreManager.COLLECTION_USERS)
                    .document(user.uid)
                val privateRef = firestore
                    .collection(FirestoreManager.COLLECTION_USER_PRIVATE)
                    .document(user.uid)

                tx.set(
                    usernameRef,
                    mapOf(
                        "uid" to user.uid,
                        "username" to cleanUsername,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    userRef,
                    mapOf(
                        "uid" to user.uid,
                        "username" to cleanUsername,
                        "usernameLowercase" to usernameLower,
                        "role" to DEFAULT_PLAYER_ROLE,
                        "balance" to 0L,
                        "initialBalance" to 0L,
                        "totalCredits" to 0L,
                        "totalDebits" to 0L,
                        "isActive" to true,
                        "isArchived" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    privateRef,
                    mapOf(
                        "uid" to user.uid,
                        "email" to cleanEmail,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val session = AuthUserSession(
                uid = user.uid,
                email = user.email,
                username = cleanUsername,
                role = DEFAULT_PLAYER_ROLE
            )
            _authState.value = AuthState.Authenticated(session)
            AppResult.Success(session)
        } catch (e: IllegalStateException) {
            rollbackUser(createdUser)
            _authState.value = AuthState.Unauthenticated
            AppResult.Error(e.message ?: "Username is already taken.")
        } catch (e: Exception) {
            rollbackUser(createdUser)
            _authState.value = AuthState.Unauthenticated
            AppResult.Error(
                if (e is FirebaseFirestoreException) mapFirestoreException(e)
                else mapAuthException(e)
            )
        } finally {
            isRegistering = false
        }
    }

    override suspend fun refreshSession() {
        val user = auth.currentUser
        if (user == null) {
            _authState.value = AuthState.Unauthenticated
            return
        }
        _authState.value = AuthState.Loading
        _authState.value = resolveAuthState(user)
    }

    override fun signOut() {
        // 1. Remove all active Firestore snapshot listeners before clearing auth credentials.
        onBeforeSignOut()
        // 2. Immediately transition UI out of authenticated screens.
        _authState.value = AuthState.Unauthenticated
        // 3. Sign out from Firebase Authentication.
        auth.signOut()
    }

    /**
     * Verifies that the authenticated user has a valid `users/{uid}` Firestore profile.
     * Every account in ChipVaultX operates under the single `player` role.
     */
    private suspend fun resolveAuthState(user: FirebaseUser): AuthState {
        return try {
            val profileDoc = firestore
                .collection(FirestoreManager.COLLECTION_USERS)
                .document(user.uid)
                .get()
                .await()

            if (!profileDoc.exists()) {
                return AuthState.MissingProfile(
                    uid = user.uid,
                    email = user.email,
                    message = "No ChipVaultX player profile was found for this account. " +
                        "Please sign out and register a new profile."
                )
            }

            val username = profileDoc.getString("username")?.trim().orEmpty()
            if (username.isEmpty()) {
                return AuthState.MissingProfile(
                    uid = user.uid,
                    email = user.email,
                    message = "Your Firestore profile is incomplete (missing username). " +
                        "Access cannot be granted until it is repaired."
                )
            }

            AuthState.Authenticated(
                AuthUserSession(
                    uid = user.uid,
                    email = user.email,
                    username = username,
                    role = DEFAULT_PLAYER_ROLE
                )
            )
        } catch (e: FirebaseFirestoreException) {
            AuthState.MissingProfile(
                uid = user.uid,
                email = user.email,
                message = mapFirestoreException(e)
            )
        } catch (e: Exception) {
            AuthState.MissingProfile(
                uid = user.uid,
                email = user.email,
                message = e.localizedMessage ?: "Unable to verify your player profile."
            )
        }
    }

    private suspend fun rollbackUser(user: FirebaseUser?) {
        if (user == null) return
        try {
            user.delete().await()
        } catch (_: Exception) {
            onBeforeSignOut()
            auth.signOut()
        }
    }

    private fun mapAuthException(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException -> "Invalid email or password."
        is FirebaseAuthInvalidUserException -> "No account found with that email address."
        is FirebaseAuthUserCollisionException -> "An account with this email address already exists."
        is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            else -> e.localizedMessage ?: "Authentication failed."
        }
        else -> e.localizedMessage ?: "An unexpected authentication error occurred."
    }

    private fun mapFirestoreException(e: FirebaseFirestoreException): String = when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Access denied by Firestore Security Rules. Verify rules are deployed."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud database unavailable. Check your internet connection and try again."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "This username is already registered."
        else -> e.localizedMessage ?: "Database error occurred."
    }
}
