package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.iam.model.request.RoleRequest
import com.wahcah.basicmonolith.iam.model.response.RoleResponse
import com.wahcah.basicmonolith.iam.service.RoleService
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
@RequestMapping("/api/iam/roles")
class RoleController(
    private val roleService: RoleService,
) {
    @PostMapping
    fun create(@Valid @RequestBody request: RoleRequest): ResponseEntity<RoleResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(roleService.create(request))

    @GetMapping
    fun getAll(): List<RoleResponse> = roleService.getAll()

    @GetMapping("/{roleId}")
    fun getById(@PathVariable roleId: Long): RoleResponse = roleService.getById(roleId)

    @PutMapping("/{roleId}")
    fun update(
        @PathVariable roleId: Long,
        @Valid @RequestBody request: RoleRequest,
    ): RoleResponse = roleService.update(roleId, request)

    @DeleteMapping("/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable roleId: Long) = roleService.delete(roleId)
}
