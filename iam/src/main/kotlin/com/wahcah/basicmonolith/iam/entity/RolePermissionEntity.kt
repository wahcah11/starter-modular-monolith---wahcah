package com.wahcah.basicmonolith.iam.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.io.Serializable
import java.time.LocalDateTime
import java.time.ZoneOffset

data class RolePermissionId(
    var roleId: Long = 0,
    var permissionId: Long = 0,
) : Serializable

@Entity
@Table(name = "role_permissions")
@IdClass(RolePermissionId::class)
class RolePermissionEntity(
    @Id
    @Column(name = "role_id", nullable = false)
    var roleId: Long,

    @Id
    @Column(name = "permission_id", nullable = false)
    var permissionId: Long,

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(6)", updatable = false)
    var createdAt: LocalDateTime? = null,
) {
    @PrePersist
    fun onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC)
    }
}
