package com.wahcah.basicmonolith.iam.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class PermissionRequest(
    @field:NotBlank(message = "Kode permission wajib diisi")
    @field:Size(max = 150, message = "Kode permission maksimal 150 karakter")
    @field:Pattern(
        regexp = "^[a-z][a-z0-9_]*\\.[a-z][a-z0-9_]*\\.[a-z][a-z0-9_]*$",
        message = "Kode permission harus menggunakan format modul.fitur.aksi",
    )
    val kodePermission: String,

    @field:Size(max = 100, message = "Nama permission maksimal 100 karakter")
    val namaPermission: String? = null,

    @field:Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    val deskripsi: String? = null,
)
