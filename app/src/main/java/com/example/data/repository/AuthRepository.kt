package com.example.data.repository

import android.util.Patterns
import com.example.data.local.MaviDao
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class AuthRepository(
    private val dao: MaviDao,
    private val preferences: PreferencesRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCurrentUser(): Flow<UserProfile?> =
        preferences.currentUserId.flatMapLatest { userId ->
            if (userId.isNullOrBlank()) {
                flowOf(null)
            } else {
                dao.observeUserById(userId).map { entity -> entity?.toDomain() }
            }
        }

    suspend fun signUp(username: String, email: String, password: String): Result<UserProfile> {
        val cleanName = username.trim()
        val cleanEmail = email.trim().lowercase()

        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter a username (at least 2 characters)."))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalStateException("An account with this email already exists. Please log in."))
        }

        val salt = generateSalt()
        val hash = hashPassword(password, salt)
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            username = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            salt = salt,
            avatarUri = null,
            createdAt = System.currentTimeMillis()
        )
        dao.insertUser(user)
        preferences.setCurrentUserId(user.id)
        return Result.success(user.toDomain())
    }

    suspend fun login(email: String, password: String): Result<UserProfile> {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleanEmail. Please sign up first."))

        val computedHash = hashPassword(password, user.salt)
        if (!MessageDigest.isEqual(computedHash.toByteArray(), user.passwordHash.toByteArray())) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        preferences.setCurrentUserId(user.id)
        return Result.success(user.toDomain())
    }

    suspend fun updateProfile(
        userId: String,
        username: String,
        email: String,
        avatarUri: String?
    ): Result<UserProfile> {
        val cleanName = username.trim()
        val cleanEmail = email.trim().lowercase()

        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Username must be at least 2 characters."))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }

        val existing = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User account not found."))

        val emailOwner = dao.getUserByEmail(cleanEmail)
        if (emailOwner != null && emailOwner.id != userId) {
            return Result.failure(IllegalStateException("This email is already associated with another account."))
        }

        val updated = existing.copy(
            username = cleanName,
            email = cleanEmail,
            avatarUri = avatarUri
        )
        dao.updateUser(updated)
        return Result.success(updated.toDomain())
    }

    suspend fun logout() {
        preferences.setCurrentUserId(null)
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    private fun UserEntity.toDomain(): UserProfile = UserProfile(
        id = id,
        username = username,
        email = email,
        avatarUri = avatarUri,
        createdAt = createdAt
    )
}
