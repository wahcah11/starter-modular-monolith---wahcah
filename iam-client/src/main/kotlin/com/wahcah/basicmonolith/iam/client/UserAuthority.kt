package com.wahcah.basicmonolith.iam.client

data class UserAuthority(
    val userId: Long,
    val permissions: Set<String>,
)
