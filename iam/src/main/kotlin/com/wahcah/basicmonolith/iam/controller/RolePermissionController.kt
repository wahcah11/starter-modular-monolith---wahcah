package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.common.security.RequirePermission
import com.wahcah.basicmonolith.iam.model.response.PermissionResponse
import com.wahcah.basicmonolith.iam.service.RolePermissionService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/iam/roles/{roleId}/permissions")
class RolePermissionController(
    private val rolePermissionService: RolePermissionService,
) {
    @GetMapping
    @RequirePermission("iam.role_permission.read")
    fun getPermissions(@PathVariable roleId: Long): List<PermissionResponse> =
        rolePermissionService.getPermissions(roleId)

    @PutMapping("/{permissionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission("iam.role_permission.assign")
    fun assignPermission(@PathVariable roleId: Long, @PathVariable permissionId: Long) =
        rolePermissionService.assignPermission(roleId, permissionId)

    @DeleteMapping("/{permissionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission("iam.role_permission.unassign")
    fun unassignPermission(@PathVariable roleId: Long, @PathVariable permissionId: Long) =
        rolePermissionService.unassignPermission(roleId, permissionId)
}
