package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.PermissionEntity
import com.wahcah.basicmonolith.iam.exception.PermissionAlreadyExistsException
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.model.request.PermissionRequest
import com.wahcah.basicmonolith.iam.model.response.PermissionResponse
import com.wahcah.basicmonolith.iam.repository.PermissionRepository
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PermissionService(
    private val permissionRepository: PermissionRepository,
    private val rolePermissionRepository: RolePermissionRepository,
) {
    @Transactional
    fun create(request: PermissionRequest): PermissionResponse {
        val kodePermission = request.kodePermission.trim()
        if (permissionRepository.existsByKodePermission(kodePermission)) {
            throw PermissionAlreadyExistsException()
        }

        val permission = PermissionEntity(
            kodePermission = kodePermission,
            namaPermission = request.namaPermission.normalizedText(),
            deskripsi = request.deskripsi.normalizedText(),
        )

        return try {
            permissionRepository.saveAndFlush(permission).toResponse()
        } catch (_: DataIntegrityViolationException) {
            throw PermissionAlreadyExistsException()
        }
    }

    @Transactional(readOnly = true)
    fun getAll(): List<PermissionResponse> =
        permissionRepository.findAllByOrderByKodePermissionAsc().map { it.toResponse() }

    @Transactional(readOnly = true)
    fun getById(permissionId: Long): PermissionResponse = findPermission(permissionId).toResponse()

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun update(permissionId: Long, request: PermissionRequest): PermissionResponse {
        val permission = findPermission(permissionId)
        val kodePermission = request.kodePermission.trim()

        if (permission.kodePermission != kodePermission &&
            permissionRepository.existsByKodePermission(kodePermission)
        ) {
            throw PermissionAlreadyExistsException()
        }

        permission.kodePermission = kodePermission
        permission.namaPermission = request.namaPermission.normalizedText()
        permission.deskripsi = request.deskripsi.normalizedText()

        return try {
            permissionRepository.saveAndFlush(permission).toResponse()
        } catch (_: DataIntegrityViolationException) {
            throw PermissionAlreadyExistsException()
        }
    }

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun delete(permissionId: Long) {
        val permission = findPermission(permissionId)
        rolePermissionRepository.deleteByPermissionId(permissionId)
        permissionRepository.delete(permission)
    }

    private fun findPermission(permissionId: Long): PermissionEntity = permissionRepository.findById(permissionId)
        .orElseThrow { ResourceNotFoundException("Permission dengan ID $permissionId tidak ditemukan") }

    private fun String?.normalizedText() = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun PermissionEntity.toResponse() = PermissionResponse(
        id = requireNotNull(id) { "Permission yang tersimpan harus memiliki ID" },
        kodePermission = kodePermission,
        namaPermission = namaPermission,
        deskripsi = deskripsi,
    )
}
