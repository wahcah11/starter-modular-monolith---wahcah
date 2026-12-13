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

data class UserRoleId(
    var userId: Long = 0,
    var roleId: Long = 0,
) : Serializable

@Entity
@Table(name = "user_roles")
@IdClass(UserRoleId::class)
class UserRoleEntity(
    @Id
    @Column(name = "user_id", nullable = false)
    var userId: Long,

    @Id
    @Column(name = "role_id", nullable = false)
    var roleId: Long,

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(6)", updatable = false)
    var createdAt: LocalDateTime? = null,
) {
    @PrePersist
    fun onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC)
    }
}
