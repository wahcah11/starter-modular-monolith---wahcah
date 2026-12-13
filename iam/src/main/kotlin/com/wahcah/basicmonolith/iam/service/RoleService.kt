package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.RoleEntity
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.exception.RoleAlreadyExistsException
import com.wahcah.basicmonolith.iam.model.request.RoleRequest
import com.wahcah.basicmonolith.iam.model.response.RoleResponse
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.springframework.cache.annotation.CacheEvict
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale

@Service
class RoleService(
    private val roleRepository: RoleRepository,
    private val userRoleRepository: UserRoleRepository,
    private val rolePermissionRepository: RolePermissionRepository,
) {
    @Transactional
    fun create(request: RoleRequest): RoleResponse {
        val kodeSysRole = normalizeCode(request.kodeSysRole)
        if (roleRepository.existsByKodeSysRole(kodeSysRole)) {
            throw RoleAlreadyExistsException()
        }

        val role = RoleEntity(
            namaRole = request.namaRole.trim(),
            kodeSysRole = kodeSysRole,
            deskripsi = request.deskripsi.normalizedText(),
        )

        return try {
            roleRepository.saveAndFlush(role).toResponse()
        } catch (_: DataIntegrityViolationException) {
            throw RoleAlreadyExistsException()
        }
    }

    @Transactional(readOnly = true)
    fun getAll(): List<RoleResponse> = roleRepository.findAllByOrderByNamaRoleAsc().map { it.toResponse() }

    @Transactional(readOnly = true)
    fun getById(roleId: Long): RoleResponse = findRole(roleId).toResponse()

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun update(roleId: Long, request: RoleRequest): RoleResponse {
        val role = findRole(roleId)
        val kodeSysRole = normalizeCode(request.kodeSysRole)

        if (role.kodeSysRole != kodeSysRole && roleRepository.existsByKodeSysRole(kodeSysRole)) {
            throw RoleAlreadyExistsException()
        }

        role.namaRole = request.namaRole.trim()
        role.kodeSysRole = kodeSysRole
        role.deskripsi = request.deskripsi.normalizedText()

        return try {
            roleRepository.saveAndFlush(role).toResponse()
        } catch (_: DataIntegrityViolationException) {
            throw RoleAlreadyExistsException()
        }
    }

    @Transactional
    @CacheEvict(cacheNames = [IamAccessClientImpl.ACCESS_CACHE_NAME], allEntries = true)
    fun delete(roleId: Long) {
        val role = findRole(roleId)
        userRoleRepository.deleteByRoleId(roleId)
        rolePermissionRepository.deleteByRoleId(roleId)
        roleRepository.delete(role)
    }

    private fun findRole(roleId: Long): RoleEntity = roleRepository.findById(roleId)
        .orElseThrow { ResourceNotFoundException("Role dengan ID $roleId tidak ditemukan") }

    private fun normalizeCode(code: String) = code.trim().uppercase(Locale.ROOT)

    private fun String?.normalizedText() = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun RoleEntity.toResponse() = RoleResponse(
        id = requireNotNull(id) { "Role yang tersimpan harus memiliki ID" },
        namaRole = namaRole,
        kodeSysRole = kodeSysRole,
        deskripsi = deskripsi,
    )
}
