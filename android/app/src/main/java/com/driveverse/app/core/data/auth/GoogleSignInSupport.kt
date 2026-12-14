package com.driveverse.app.core.data.auth

import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.AuthSession

internal suspend fun exchangeGoogleIdTokenResult(
    tokenResult: AuthResult<String>,
    authRepository: AuthRepository,
): AuthResult<AuthSession> = when (tokenResult) {
    is AuthResult.Failure -> AuthResult.Failure(tokenResult.error)
    is AuthResult.Success -> authRepository.signInWithGoogleIdToken(tokenResult.value)
}

internal object AuthFailureMessages {
    fun message(code: AuthFailureCode): String = when (code) {
        AuthFailureCode.CONFIGURATION_MISSING -> "Authentication is unavailable in this build."
        AuthFailureCode.INVALID_CREDENTIALS -> "Email or password is incorrect."
        AuthFailureCode.INVALID_EMAIL -> "Enter a valid email address."
        AuthFailureCode.WEAK_PASSWORD -> "Choose a stronger password."
        AuthFailureCode.EMAIL_ALREADY_IN_USE -> "This account could not be created with those details. Try signing in or resetting your password."
        AuthFailureCode.REAUTHENTICATION_REQUIRED -> "For security, sign in again and retry this action."
        AuthFailureCode.USER_DISABLED -> "This account is unavailable. Contact support if you think this is a mistake."
        AuthFailureCode.TOO_MANY_REQUESTS -> "Too many attempts. Wait a while, then try again."
        AuthFailureCode.NETWORK_UNAVAILABLE -> "Connect to the internet and try again."
        AuthFailureCode.GOOGLE_SIGN_IN_CANCELLED -> "Google sign-in was cancelled."
        AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE -> "Google sign-in is unavailable in this build."
        AuthFailureCode.UNKNOWN -> "Authentication could not be completed. Try again."
    }
}
