package com.driveverse.app.core.domain.account

object AccountInputValidator {
    private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val allowedPhoneCharacters = Regex("^[+0-9(). -]+$")

    fun normalizeEmail(value: String): String = value.trim().lowercase()

    fun validEmail(value: String): Boolean {
        val email = normalizeEmail(value)
        return email.length <= 254 && emailPattern.matches(email)
    }

    fun validPassword(value: String): Boolean = value.length in 8..128

    fun normalizeDisplayName(value: String): String? = value.trim()
        .takeIf { it.length in 1..60 && it.none(Char::isISOControl) }

    fun normalizePhoneNumber(value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty() || !allowedPhoneCharacters.matches(trimmed)) return null
        val digits = trimmed.filter(Char::isDigit)
        if (digits.length !in 7..15) return null
        val hasLeadingPlus = trimmed.startsWith('+')
        if (trimmed.count { it == '+' } > 1 || (!hasLeadingPlus && trimmed.contains('+'))) return null
        return (if (hasLeadingPlus) "+" else "") + digits
    }

    fun normalizeRelationship(value: String): String? {
        val relationship = value.trim()
        if (relationship.isEmpty()) return null
        return relationship.takeIf { it.length <= 40 && it.none(Char::isISOControl) }
    }
}
