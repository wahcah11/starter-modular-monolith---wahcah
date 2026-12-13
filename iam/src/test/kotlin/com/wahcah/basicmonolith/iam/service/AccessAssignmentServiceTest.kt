package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.PermissionEntity
import com.wahcah.basicmonolith.iam.entity.RoleEntity
import com.wahcah.basicmonolith.iam.entity.RolePermissionEntity
import com.wahcah.basicmonolith.iam.entity.UserRoleEntity
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.repository.PermissionRepository
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AccessAssignmentServiceTest {
    private lateinit var userRepository: UserRepository
    private lateinit var roleRepository: RoleRepository
    private lateinit var permissionRepository: PermissionRepository
    private lateinit var userRoleRepository: UserRoleRepository
    private lateinit var rolePermissionRepository: RolePermissionRepository
    private lateinit var userRoleService: UserRoleService
    private lateinit var rolePermissionService: RolePermissionService

    @BeforeEach
    fun setUp() {
        userRepository = mock()
        roleRepository = mock()
        permissionRepository = mock()
        userRoleRepository = mock()
        rolePermissionRepository = mock()
        userRoleService = UserRoleService(userRepository, roleRepository, userRoleRepository)
        rolePermissionService = RolePermissionService(roleRepository, permissionRepository, rolePermissionRepository)
    }

    @Test
    fun `assign role menyimpan pasangan user dan role`() {
        whenever(userRepository.existsById(1L)).thenReturn(true)
        whenever(roleRepository.existsById(2L)).thenReturn(true)
        whenever(userRoleRepository.existsByUserIdAndRoleId(1L, 2L)).thenReturn(false)

        userRoleService.assignRole(1L, 2L)

        val assignmentCaptor = argumentCaptor<UserRoleEntity>()
        verify(userRoleRepository).save(assignmentCaptor.capture())
        assertEquals(1L, assignmentCaptor.firstValue.userId)
        assertEquals(2L, assignmentCaptor.firstValue.roleId)
    }

    @Test
    fun `assign role menolak user yang tidak ditemukan`() {
        whenever(userRepository.existsById(99L)).thenReturn(false)

        assertFailsWith<ResourceNotFoundException> {
            userRoleService.assignRole(99L, 2L)
        }

        verify(userRoleRepository, never()).save(any())
    }

    @Test
    fun `get roles mengembalikan role berdasarkan user`() {
        whenever(userRepository.existsById(1L)).thenReturn(true)
        whenever(userRoleRepository.findByUserId(1L)).thenReturn(
            listOf(UserRoleEntity(userId = 1L, roleId = 2L)),
        )
        whenever(roleRepository.findAllById(listOf(2L))).thenReturn(
            listOf(RoleEntity(id = 2L, namaRole = "Administrator", kodeSysRole = "ADMIN")),
        )

        val roles = userRoleService.getRoles(1L)

        assertEquals(1, roles.size)
        assertEquals("ADMIN", roles.first().kodeSysRole)
    }

    @Test
    fun `assign permission menyimpan pasangan role dan permission`() {
        whenever(roleRepository.existsById(1L)).thenReturn(true)
        whenever(permissionRepository.existsById(2L)).thenReturn(true)
        whenever(rolePermissionRepository.existsByRoleIdAndPermissionId(1L, 2L)).thenReturn(false)

        rolePermissionService.assignPermission(1L, 2L)

        val assignmentCaptor = argumentCaptor<RolePermissionEntity>()
        verify(rolePermissionRepository).save(assignmentCaptor.capture())
        assertEquals(1L, assignmentCaptor.firstValue.roleId)
        assertEquals(2L, assignmentCaptor.firstValue.permissionId)
    }

    @Test
    fun `get permissions mengembalikan permission berdasarkan role`() {
        whenever(roleRepository.existsById(1L)).thenReturn(true)
        whenever(rolePermissionRepository.findByRoleId(1L)).thenReturn(
            listOf(RolePermissionEntity(roleId = 1L, permissionId = 2L)),
        )
        whenever(permissionRepository.findAllById(listOf(2L))).thenReturn(
            listOf(PermissionEntity(id = 2L, kodePermission = "inventory.product.edit")),
        )

        val permissions = rolePermissionService.getPermissions(1L)

        assertEquals(1, permissions.size)
        assertEquals("inventory.product.edit", permissions.first().kodePermission)
    }
}
