package com.wahcah.basicmonolith.iam.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:NotBlank(message = "Nama wajib diisi")
    @field:Size(max = 100, message = "Nama maksimal 100 karakter")
    val nama: String,

    @field:NotBlank(message = "Email wajib diisi")
    @field:Email(message = "Format email tidak valid")
    @field:Size(max = 254, message = "Email maksimal 254 karakter")
    val email: String,

    @field:NotBlank(message = "Username wajib diisi")
    @field:Pattern(
        regexp = "^[a-zA-Z0-9._]{3,50}$",
        message = "Username harus 3-50 karakter dan hanya berisi huruf, angka, titik, atau underscore",
    )
    val username: String,

    @field:NotBlank(message = "Password wajib diisi")
    @field:Size(min = 8, max = 72, message = "Password harus 8-72 karakter")
    val password: String,
)
