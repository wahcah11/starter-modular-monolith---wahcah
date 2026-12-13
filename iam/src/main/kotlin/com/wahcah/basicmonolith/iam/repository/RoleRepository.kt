package com.wahcah.basicmonolith.iam.repository

import com.wahcah.basicmonolith.iam.entity.RoleEntity
import org.springframework.data.jpa.repository.JpaRepository

interface RoleRepository : JpaRepository<RoleEntity, Long> {
    fun existsByKodeSysRole(kodeSysRole: String): Boolean

    fun findByKodeSysRole(kodeSysRole: String): RoleEntity?

    fun findAllByOrderByNamaRoleAsc(): List<RoleEntity>
}
