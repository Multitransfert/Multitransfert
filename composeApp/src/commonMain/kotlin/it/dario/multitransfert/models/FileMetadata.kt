package it.dario.multitransfert.models

import kotlinx.serialization.Serializable

@Serializable
data class FileMetadata(
    val id: String? = null,
    val name: String,
    val size: Long,
    val githubAssetId: Long? = null,
    val downloadUrl: String? = null,
    val createdAt: String? = null,
    val senderId: String
)
