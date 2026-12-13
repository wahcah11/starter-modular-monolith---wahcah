package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.client.IamAccessClient
import com.wahcah.basicmonolith.iam.client.UserAuthority
import com.wahcah.basicmonolith.iam.repository.PermissionRepository
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import com.wahcah.basicmonolith.iam.repository.UserRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class IamAccessClientImpl(
    private val userRepository: UserRepository,
    private val userRoleRepository: UserRoleRepository,
    private val rolePermissionRepository: RolePermissionRepository,
    private val permissionRepository: PermissionRepository,
) : IamAccessClient {
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = [ACCESS_CACHE_NAME], key = "#userId")
    override fun findActiveUserAuthority(userId: Long): UserAuthority? {
        val user = userRepository.findById(userId).orElse(null)
            ?.takeIf { it.isActive }
            ?: return null

        val roleIds = userRoleRepository.findByUserId(requireNotNull(user.id)).map { it.roleId }
        if (roleIds.isEmpty()) {
            return UserAuthority(userId = userId, permissions = emptySet())
        }

        val permissionIds = rolePermissionRepository.findByRoleIdIn(roleIds).map { it.permissionId }.distinct()
        val permissions = if (permissionIds.isEmpty()) {
            emptySet()
        } else {
            permissionRepository.findAllById(permissionIds).map { it.kodePermission }.toSet()
        }

        return UserAuthority(userId = userId, permissions = permissions)
    }

    companion object {
        const val ACCESS_CACHE_NAME = "iamUserAccess"
    }
}
