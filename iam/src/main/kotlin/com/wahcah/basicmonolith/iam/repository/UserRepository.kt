package com.wahcah.basicmonolith.iam.repository

import com.wahcah.basicmonolith.iam.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository

interface UserRepository : JpaRepository<UserEntity, Long> {
    fun existsByEmail(email: String): Boolean

    fun existsByUsername(username: String): Boolean

    fun findByEmailOrUsername(email: String, username: String): UserEntity?
}
