package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.PermissionEntity
import com.wahcah.basicmonolith.iam.entity.RolePermissionEntity
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.model.response.PermissionResponse
import com.wahcah.basicmonolith.iam.repository.PermissionRepository
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RolePermissionService(
    private val roleRepository: RoleRepository,
    private val permissionRepository: PermissionRepository,
    private val rolePermissionRepository: RolePermissionRepository,
) {
    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun assignPermission(roleId: Long, permissionId: Long) {
        ensureRoleExists(roleId)
        ensurePermissionExists(permissionId)

        if (!rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permissionId)) {
            rolePermissionRepository.save(
                RolePermissionEntity(roleId = roleId, permissionId = permissionId),
            )
        }
    }

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun unassignPermission(roleId: Long, permissionId: Long) {
        ensureRoleExists(roleId)
        ensurePermissionExists(permissionId)
        rolePermissionRepository.deleteByRoleIdAndPermissionId(roleId, permissionId)
    }

    @Transactional(readOnly = true)
    fun getPermissions(roleId: Long): List<PermissionResponse> {
        ensureRoleExists(roleId)
        val permissionIds = rolePermissionRepository.findByRoleId(roleId).map { it.permissionId }
        if (permissionIds.isEmpty()) {
            return emptyList()
        }

        return permissionRepository.findAllById(permissionIds)
            .sortedBy { it.kodePermission }
            .map { it.toResponse() }
    }

    private fun ensureRoleExists(roleId: Long) {
        if (!roleRepository.existsById(roleId)) {
            throw ResourceNotFoundException("Role dengan ID $roleId tidak ditemukan")
        }
    }

    private fun ensurePermissionExists(permissionId: Long) {
        if (!permissionRepository.existsById(permissionId)) {
            throw ResourceNotFoundException("Permission dengan ID $permissionId tidak ditemukan")
        }
    }

    private fun PermissionEntity.toResponse() = PermissionResponse(
        id = requireNotNull(id) { "Permission yang tersimpan harus memiliki ID" },
        kodePermission = kodePermission,
        namaPermission = namaPermission,
        deskripsi = deskripsi,
    )
}
