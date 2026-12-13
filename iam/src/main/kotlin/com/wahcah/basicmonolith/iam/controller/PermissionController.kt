package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.common.security.RequirePermission
import com.wahcah.basicmonolith.iam.model.request.PermissionRequest
import com.wahcah.basicmonolith.iam.model.response.PermissionResponse
import com.wahcah.basicmonolith.iam.service.PermissionService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/iam/permissions")
class PermissionController(
    private val permissionService: PermissionService,
) {
    @PostMapping
    @RequirePermission("iam.permission.create")
    fun create(@Valid @RequestBody request: PermissionRequest): ResponseEntity<PermissionResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(permissionService.create(request))

    @GetMapping
    @RequirePermission("iam.permission.read")
    fun getAll(): List<PermissionResponse> = permissionService.getAll()

    @GetMapping("/{permissionId}")
    @RequirePermission("iam.permission.read")
    fun getById(@PathVariable permissionId: Long): PermissionResponse = permissionService.getById(permissionId)

    @PutMapping("/{permissionId}")
    @RequirePermission("iam.permission.update")
    fun update(
        @PathVariable permissionId: Long,
        @Valid @RequestBody request: PermissionRequest,
    ): PermissionResponse = permissionService.update(permissionId, request)

    @DeleteMapping("/{permissionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission("iam.permission.delete")
    fun delete(@PathVariable permissionId: Long) = permissionService.delete(permissionId)
}
