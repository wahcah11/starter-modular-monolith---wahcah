package com.wahcah.basicmonolith.iam.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:NotBlank(message = "Email atau username wajib diisi")
    @field:Size(max = 254, message = "Email atau username maksimal 254 karakter")
    val identifier: String,

    @field:NotBlank(message = "Password wajib diisi")
    @field:Size(max = 72, message = "Password maksimal 72 karakter")
    val password: String,
)
