package com.wahcah.basicmonolith.iam.repository

import com.wahcah.basicmonolith.iam.entity.UserRoleEntity
import com.wahcah.basicmonolith.iam.entity.UserRoleId
import org.springframework.data.jpa.repository.JpaRepository

interface UserRoleRepository : JpaRepository<UserRoleEntity, UserRoleId> {
    fun existsByUserIdAndRoleId(userId: Long, roleId: Long): Boolean

    fun findByUserId(userId: Long): List<UserRoleEntity>

    fun deleteByUserIdAndRoleId(userId: Long, roleId: Long): Long

    fun deleteByRoleId(roleId: Long): Long
}
