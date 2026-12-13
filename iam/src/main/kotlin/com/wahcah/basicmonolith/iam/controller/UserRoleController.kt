package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.common.security.RequirePermission
import com.wahcah.basicmonolith.iam.model.response.RoleResponse
import com.wahcah.basicmonolith.iam.service.UserRoleService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/iam/users/{userId}/roles")
class UserRoleController(
    private val userRoleService: UserRoleService,
) {
    @GetMapping
    @RequirePermission("iam.user_role.read")
    fun getRoles(@PathVariable userId: Long): List<RoleResponse> = userRoleService.getRoles(userId)

    @PutMapping("/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission("iam.user_role.assign")
    fun assignRole(@PathVariable userId: Long, @PathVariable roleId: Long) =
        userRoleService.assignRole(userId, roleId)

    @DeleteMapping("/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission("iam.user_role.unassign")
    fun unassignRole(@PathVariable userId: Long, @PathVariable roleId: Long) =
        userRoleService.unassignRole(userId, roleId)
}
