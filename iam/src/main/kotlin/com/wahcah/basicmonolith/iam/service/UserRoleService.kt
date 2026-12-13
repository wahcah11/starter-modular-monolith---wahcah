package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.RoleEntity
import com.wahcah.basicmonolith.iam.entity.UserRoleEntity
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.model.response.RoleResponse
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserRoleService(
    private val userRepository: UserRepository,
    private val roleRepository: RoleRepository,
    private val userRoleRepository: UserRoleRepository,
) {
    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun assignRole(userId: Long, roleId: Long) {
        ensureUserExists(userId)
        ensureRoleExists(roleId)

        if (!userRoleRepository.existsByUserIdAndRoleId(userId, roleId)) {
            userRoleRepository.save(UserRoleEntity(userId = userId, roleId = roleId))
        }
    }

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun unassignRole(userId: Long, roleId: Long) {
        ensureUserExists(userId)
        ensureRoleExists(roleId)
        userRoleRepository.deleteByUserIdAndRoleId(userId, roleId)
    }

    @Transactional(readOnly = true)
    fun getRoles(userId: Long): List<RoleResponse> {
        ensureUserExists(userId)
        val roleIds = userRoleRepository.findByUserId(userId).map { it.roleId }
        if (roleIds.isEmpty()) {
            return emptyList()
        }

        return roleRepository.findAllById(roleIds)
            .sortedBy { it.namaRole }
            .map { it.toResponse() }
    }

    private fun ensureUserExists(userId: Long) {
        if (!userRepository.existsById(userId)) {
            throw ResourceNotFoundException("User dengan ID $userId tidak ditemukan")
        }
    }

    private fun ensureRoleExists(roleId: Long) {
        if (!roleRepository.existsById(roleId)) {
            throw ResourceNotFoundException("Role dengan ID $roleId tidak ditemukan")
        }
    }

    private fun RoleEntity.toResponse() = RoleResponse(
        id = requireNotNull(id) { "Role yang tersimpan harus memiliki ID" },
        namaRole = namaRole,
        kodeSysRole = kodeSysRole,
        deskripsi = deskripsi,
    )
}
