package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.PermissionEntity
import com.wahcah.basicmonolith.iam.model.request.PermissionRequest
import com.wahcah.basicmonolith.iam.repository.PermissionRepository
import com.wahcah.basicmonolith.iam.repository.RolePermissionRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PermissionServiceTest {
    private lateinit var permissionRepository: PermissionRepository
    private lateinit var rolePermissionRepository: RolePermissionRepository
    private lateinit var permissionService: PermissionService

    @BeforeEach
    fun setUp() {
        permissionRepository = mock()
        rolePermissionRepository = mock()
        permissionService = PermissionService(permissionRepository, rolePermissionRepository)
    }

    @Test
    fun `create menyimpan permission dengan format modul fitur aksi`() {
        whenever(permissionRepository.existsByKodePermission("inventory.product.edit")).thenReturn(false)
        whenever(permissionRepository.saveAndFlush(any<PermissionEntity>())).thenAnswer { invocation ->
            invocation.getArgument<PermissionEntity>(0).apply { id = 1L }
        }

        val response = permissionService.create(
            PermissionRequest(
                kodePermission = "inventory.product.edit",
                namaPermission = "  Edit Product  ",
                deskripsi = "   ",
            ),
        )

        val permissionCaptor = argumentCaptor<PermissionEntity>()
        verify(permissionRepository).saveAndFlush(permissionCaptor.capture())
        assertEquals("inventory.product.edit", permissionCaptor.firstValue.kodePermission)
        assertEquals("Edit Product", permissionCaptor.firstValue.namaPermission)
        assertNull(permissionCaptor.firstValue.deskripsi)
        assertEquals(1L, response.id)
    }

    @Test
    fun `delete membersihkan role permissions`() {
        val permission = PermissionEntity(id = 1L, kodePermission = "inventory.product.edit")
        whenever(permissionRepository.findById(1L)).thenReturn(Optional.of(permission))

        permissionService.delete(1L)

        verify(rolePermissionRepository).deleteByPermissionId(1L)
        verify(permissionRepository).delete(permission)
    }
}
