package com.sortify.aurora.domain

sealed interface Reputation {
    data object Unavailable : Reputation

    data object Unknown : Reputation

    data object Clean : Reputation

    data class Flagged(val detections: Int, val engines: Int) : Reputation
}

interface ReputationProvider {
    val name: String
    suspend fun lookup(sha256: String): Reputation
}

object DisabledReputationProvider : ReputationProvider {
    override val name: String = "nonaktif"
    override suspend fun lookup(sha256: String): Reputation = Reputation.Unavailable
}

fun isValidSha256(hex: String): Boolean = hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
