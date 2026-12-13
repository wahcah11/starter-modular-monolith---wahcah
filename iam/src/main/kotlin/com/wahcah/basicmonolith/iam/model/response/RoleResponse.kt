package com.wahcah.basicmonolith.iam.model.response

data class RoleResponse(
    val id: Long,
    val namaRole: String,
    val kodeSysRole: String,
    val deskripsi: String?,
)
