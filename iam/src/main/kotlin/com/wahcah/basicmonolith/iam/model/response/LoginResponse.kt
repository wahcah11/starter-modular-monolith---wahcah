package com.wahcah.basicmonolith.iam.model.response

data class LoginResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val permissions: List<String>,
    val user: UserResponse,
)
