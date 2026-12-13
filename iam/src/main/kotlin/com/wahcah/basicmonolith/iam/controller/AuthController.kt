package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.common.security.Public
import com.wahcah.basicmonolith.iam.model.request.LoginRequest
import com.wahcah.basicmonolith.iam.model.request.RegisterRequest
import com.wahcah.basicmonolith.iam.model.response.LoginResponse
import com.wahcah.basicmonolith.iam.model.response.UserResponse
import com.wahcah.basicmonolith.iam.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/iam/auth")
class AuthController(
    private val authService: AuthService,
) {
    @Public
    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<UserResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request))

    @Public
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): LoginResponse = authService.login(request)
}
