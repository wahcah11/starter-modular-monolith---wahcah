package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.model.request.PermissionRequest
import com.wahcah.basicmonolith.iam.model.request.RoleRequest
import com.wahcah.basicmonolith.iam.model.response.PermissionResponse
import com.wahcah.basicmonolith.iam.model.response.RoleResponse
import com.wahcah.basicmonolith.iam.service.PermissionService
import com.wahcah.basicmonolith.iam.service.RolePermissionService
import com.wahcah.basicmonolith.iam.service.RoleService
import com.wahcah.basicmonolith.iam.service.UserRoleService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class AccessControlControllerTest {
    private lateinit var roleService: RoleService
    private lateinit var permissionService: PermissionService
    private lateinit var userRoleService: UserRoleService
    private lateinit var rolePermissionService: RolePermissionService
    private lateinit var mockMvc: MockMvc

    private val roleResponse = RoleResponse(
        id = 1L,
        namaRole = "Administrator",
        kodeSysRole = "ADMIN",
        deskripsi = null,
    )
    private val permissionResponse = PermissionResponse(
        id = 2L,
        kodePermission = "inventory.product.edit",
        namaPermission = "Edit Product",
        deskripsi = null,
    )

    @BeforeEach
    fun setUp() {
        roleService = mock()
        permissionService = mock()
        userRoleService = mock()
        rolePermissionService = mock()
        mockMvc = MockMvcBuilders.standaloneSetup(
            RoleController(roleService),
            PermissionController(permissionService),
            UserRoleController(userRoleService),
            RolePermissionController(rolePermissionService),
        )
            .setControllerAdvice(IamExceptionHandler())
            .build()
    }

    @Test
    fun `role controller menyediakan endpoint CRUD`() {
        val request = RoleRequest(namaRole = "Administrator", kodeSysRole = "admin")
        whenever(roleService.create(request)).thenReturn(roleResponse)
        whenever(roleService.getAll()).thenReturn(listOf(roleResponse))
        whenever(roleService.getById(1L)).thenReturn(roleResponse)
        whenever(roleService.update(1L, request)).thenReturn(roleResponse)

        mockMvc.perform(
            post("/api/iam/roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"namaRole":"Administrator","kodeSysRole":"admin"}"""),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.kodeSysRole").value("ADMIN"))

        mockMvc.perform(get("/api/iam/roles"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(1))

        mockMvc.perform(get("/api/iam/roles/1"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.namaRole").value("Administrator"))

        mockMvc.perform(
            put("/api/iam/roles/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"namaRole":"Administrator","kodeSysRole":"admin"}"""),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(1))

        mockMvc.perform(delete("/api/iam/roles/1"))
            .andExpect(status().isNoContent)

        verify(roleService).delete(1L)
    }

    @Test
    fun `permission controller menyediakan endpoint CRUD`() {
        val request = PermissionRequest(
            kodePermission = "inventory.product.edit",
            namaPermission = "Edit Product",
        )
        whenever(permissionService.create(request)).thenReturn(permissionResponse)
        whenever(permissionService.getAll()).thenReturn(listOf(permissionResponse))
        whenever(permissionService.getById(2L)).thenReturn(permissionResponse)
        whenever(permissionService.update(2L, request)).thenReturn(permissionResponse)

        mockMvc.perform(
            post("/api/iam/permissions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"kodePermission":"inventory.product.edit","namaPermission":"Edit Product"}""",
                ),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.kodePermission").value("inventory.product.edit"))

        mockMvc.perform(get("/api/iam/permissions"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(2))

        mockMvc.perform(get("/api/iam/permissions/2"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.namaPermission").value("Edit Product"))

        mockMvc.perform(
            put("/api/iam/permissions/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"kodePermission":"inventory.product.edit","namaPermission":"Edit Product"}""",
                ),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(2))

        mockMvc.perform(delete("/api/iam/permissions/2"))
            .andExpect(status().isNoContent)

        verify(permissionService).delete(2L)
    }

    @Test
    fun `user role controller menyediakan endpoint list assign dan unassign`() {
        whenever(userRoleService.getRoles(1L)).thenReturn(listOf(roleResponse))

        mockMvc.perform(get("/api/iam/users/1/roles"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].kodeSysRole").value("ADMIN"))

        mockMvc.perform(put("/api/iam/users/1/roles/2"))
            .andExpect(status().isNoContent)

        mockMvc.perform(delete("/api/iam/users/1/roles/2"))
            .andExpect(status().isNoContent)

        verify(userRoleService).assignRole(1L, 2L)
        verify(userRoleService).unassignRole(1L, 2L)
    }

    @Test
    fun `role permission controller menyediakan endpoint list assign dan unassign`() {
        whenever(rolePermissionService.getPermissions(1L)).thenReturn(listOf(permissionResponse))

        mockMvc.perform(get("/api/iam/roles/1/permissions"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].kodePermission").value("inventory.product.edit"))

        mockMvc.perform(put("/api/iam/roles/1/permissions/2"))
            .andExpect(status().isNoContent)

        mockMvc.perform(delete("/api/iam/roles/1/permissions/2"))
            .andExpect(status().isNoContent)

        verify(rolePermissionService).assignPermission(1L, 2L)
        verify(rolePermissionService).unassignPermission(1L, 2L)
    }

    @Test
    fun `permission controller memvalidasi format modul fitur aksi`() {
        mockMvc.perform(
            post("/api/iam/permissions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kodePermission":"invalid"}"""),
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fieldErrors.kodePermission").exists())

        verify(permissionService, never()).create(any())
    }

    @Test
    fun `controller mengembalikan 404 saat data tidak ditemukan`() {
        whenever(roleService.getById(99L)).thenThrow(ResourceNotFoundException("Role tidak ditemukan"))

        mockMvc.perform(get("/api/iam/roles/99"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("Role tidak ditemukan"))
    }
}
