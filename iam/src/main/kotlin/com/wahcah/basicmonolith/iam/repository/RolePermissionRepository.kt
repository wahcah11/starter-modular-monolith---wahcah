package com.wahcah.basicmonolith.iam.repository

import com.wahcah.basicmonolith.iam.entity.RolePermissionEntity
import com.wahcah.basicmonolith.iam.entity.RolePermissionId
import org.springframework.data.jpa.repository.JpaRepository

interface RolePermissionRepository : JpaRepository<RolePermissionEntity, RolePermissionId> {
    fun existsByRoleIdAndPermissionId(roleId: Long, permissionId: Long): Boolean

    fun findByRoleId(roleId: Long): List<RolePermissionEntity>

    fun findByRoleIdIn(roleIds: Collection<Long>): List<RolePermissionEntity>

    fun deleteByRoleIdAndPermissionId(roleId: Long, permissionId: Long): Long

    fun deleteByRoleId(roleId: Long): Long

    fun deleteByPermissionId(permissionId: Long): Long
}
