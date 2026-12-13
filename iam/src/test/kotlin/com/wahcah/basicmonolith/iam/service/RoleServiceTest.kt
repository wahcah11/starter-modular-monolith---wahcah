package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.RoleEntity
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.model.request.RoleRequest
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class RoleServiceTest {
    private lateinit var roleRepository: RoleRepository
    private lateinit var userRoleRepository: UserRoleRepository
    private lateinit var rolePermissionRepository: RolePermissionRepository
    private lateinit var roleService: RoleService

    @BeforeEach
    fun setUp() {
        roleRepository = mock()
        userRoleRepository = mock()
        rolePermissionRepository = mock()
        roleService = RoleService(roleRepository, userRoleRepository, rolePermissionRepository)
    }

    @Test
    fun `create menormalisasi data role`() {
        whenever(roleRepository.existsByKodeSysRole("ADMIN")).thenReturn(false)
        whenever(roleRepository.saveAndFlush(any<RoleEntity>())).thenAnswer { invocation ->
            invocation.getArgument<RoleEntity>(0).apply { id = 1L }
        }

        val response = roleService.create(
            RoleRequest(
                namaRole = "  Administrator  ",
                kodeSysRole = " admin ",
                deskripsi = "   ",
            ),
        )

        val roleCaptor = argumentCaptor<RoleEntity>()
        verify(roleRepository).saveAndFlush(roleCaptor.capture())
        assertEquals("Administrator", roleCaptor.firstValue.namaRole)
        assertEquals("ADMIN", roleCaptor.firstValue.kodeSysRole)
        assertNull(roleCaptor.firstValue.deskripsi)
        assertEquals(1L, response.id)
        assertEquals("ADMIN", response.kodeSysRole)
    }

    @Test
    fun `delete membersihkan user roles dan role permissions`() {
        val role = RoleEntity(id = 1L, namaRole = "Administrator", kodeSysRole = "ADMIN")
        whenever(roleRepository.findById(1L)).thenReturn(Optional.of(role))

        roleService.delete(1L)

        verify(userRoleRepository).deleteByRoleId(1L)
        verify(rolePermissionRepository).deleteByRoleId(1L)
        verify(roleRepository).delete(role)
    }

    @Test
    fun `getById menolak role yang tidak ditemukan`() {
        whenever(roleRepository.findById(99L)).thenReturn(Optional.empty())

        assertFailsWith<ResourceNotFoundException> {
            roleService.getById(99L)
        }
    }
}
