package com.wahcah.basicmonolith.iam.repository

import com.wahcah.basicmonolith.iam.entity.PermissionEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PermissionRepository : JpaRepository<PermissionEntity, Long> {
    fun existsByKodePermission(kodePermission: String): Boolean

    fun findAllByOrderByKodePermissionAsc(): List<PermissionEntity>
}
