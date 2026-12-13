package com.wahcah.basicmonolith.iam.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.time.LocalDateTime
import java.time.ZoneOffset

@Entity
@Table(name = "permissions")
class PermissionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "kode_permission", nullable = false, unique = true, length = 150)
    var kodePermission: String,

    @Column(name = "nama_permission", length = 100)
    var namaPermission: String? = null,

    @Column(length = 255)
    var deskripsi: String? = null,

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(6)", updatable = false)
    var createdAt: LocalDateTime? = null,
) {
    @PrePersist
    fun onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC)
    }
}
