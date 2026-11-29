package com.hoangpha.cityguard.domain.model


enum class VoteType {
    CONFIRMED,   // "Tôi cũng gặp tình trạng này"
    NO_LONGER    // "Không còn nữa"
}

data class Comment(
    val id: String,
    val authorName: String,
    val content: String,
    val createdAtLabel: String,
    val isOwner: Boolean = false,
    val authorAvatarUrl: String? = null
)

data class Report(
    val id: String,
    val category: IncidentCategory,
    val description: String,
    val address: String,
    val createdAtLabel: String,
    val trustLabel: String,
    val confirmCount: Int,
    val noLongerCount: Int,
    val myVote: VoteType?,
    val imageUri: String? = null,
    val comments: List<Comment> = emptyList(),
    val createdAtMillis: Long = 0L,
    val latitude: Double = 10.8012,
    val longitude: Double = 106.7145,
    val creatorId: String? = null,
    val status: String = "ACTIVE",
    val creatorName: String? = null,
    val creatorAvatarUrl: String? = null
)
