package com.shin.framepulse

import java.security.MessageDigest
import java.util.Locale

/**
 * FramePulse is 100% free: no subscriptions, no paywalls, no license checks.
 * This object only holds the voluntary "Support Developer (Tako)" URL (single source of truth),
 * the leaderboard API base URL, and developer badge recognition.
 */
object SupportConfig {

    const val CLOUD_API_BASE = "https://framepulse-api.senoyasin726.workers.dev"

    /** Voluntary support page of the developer (Tako). */
    const val TAKO_SUPPORT_URL = "https://tako.id/Lazyperson"

    private val OWNER_EMAIL_HASHES = setOf(
        "2b62710c0372adb002ffd2ce7004db2e41785da7bf8c7cf5df2d9908e68a5dc8",
        "1d9e68197b96aafc6eba18df3d5cb9763f8ec1f04691db9ea656fa46eb792ae4"
    )

    fun isOwnerEmail(email: String): Boolean {
        val clean = email.trim().lowercase(Locale.US)
        if (clean.isBlank()) return false
        val digest = MessageDigest.getInstance("SHA-256").digest("fp-owner:$clean".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex in OWNER_EMAIL_HASHES
    }
}
