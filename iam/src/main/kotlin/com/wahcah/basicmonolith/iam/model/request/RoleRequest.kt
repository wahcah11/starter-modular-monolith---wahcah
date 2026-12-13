package com.wahcah.basicmonolith.iam.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RoleRequest(
    @field:NotBlank(message = "Nama role wajib diisi")
    @field:Size(max = 100, message = "Nama role maksimal 100 karakter")
    val namaRole: String,

    @field:NotBlank(message = "Kode role wajib diisi")
    @field:Pattern(
        regexp = "^[A-Za-z][A-Za-z0-9_]{0,49}$",
        message = "Kode role harus diawali huruf dan hanya berisi huruf, angka, atau underscore",
    )
    val kodeSysRole: String,

    @field:Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    val deskripsi: String? = null,
)
