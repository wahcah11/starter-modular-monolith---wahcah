package com.wahcah.basicmonolith.iam.model.response

data class PermissionResponse(
    val id: Long,
    val kodePermission: String,
    val namaPermission: String?,
    val deskripsi: String?,
)
