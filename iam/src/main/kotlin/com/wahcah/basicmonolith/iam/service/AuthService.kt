package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.common.security.JwtTokenService
import com.wahcah.basicmonolith.iam.client.IamAccessClient
import com.wahcah.basicmonolith.iam.entity.UserEntity
import com.wahcah.basicmonolith.iam.entity.UserRoleEntity
import com.wahcah.basicmonolith.iam.exception.InvalidCredentialsException
import com.wahcah.basicmonolith.iam.exception.UserAlreadyExistsException
import com.wahcah.basicmonolith.iam.model.request.LoginRequest
import com.wahcah.basicmonolith.iam.model.request.RegisterRequest
import com.wahcah.basicmonolith.iam.model.response.LoginResponse
import com.wahcah.basicmonolith.iam.model.response.UserResponse
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val roleRepository: RoleRepository,
    private val userRoleRepository: UserRoleRepository,
    private val jwtTokenService: JwtTokenService,
    private val iamAccessClient: IamAccessClient,
) {
    @Transactional
    fun register(request: RegisterRequest): UserResponse {
        val email = request.email.trim().lowercase(Locale.ROOT)
        val username = request.username.trim().lowercase(Locale.ROOT)

        if (userRepository.existsByEmail(email) || userRepository.existsByUsername(username)) {
            throw UserAlreadyExistsException()
        }

        val user = UserEntity(
            nama = request.nama.trim(),
            email = email,
            username = username,
            passwordHash = requireNotNull(passwordEncoder.encode(request.password)),
        )

        val savedUser = try {
            userRepository.saveAndFlush(user)
        } catch (_: DataIntegrityViolationException) {
            throw UserAlreadyExistsException()
        }

        assignDefaultRole(requireNotNull(savedUser.id))
        return savedUser.toResponse()
    }

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): LoginResponse {
        val identifier = request.identifier.trim().lowercase(Locale.ROOT)
        val user = userRepository.findByEmailOrUsername(identifier, identifier)
            ?: throw InvalidCredentialsException()

        if (!passwordEncoder.matches(request.password, user.passwordHash) || !user.isActive) {
            throw InvalidCredentialsException()
        }

        val userId = requireNotNull(user.id)
        val permissions = iamAccessClient.findActiveUserAuthority(userId)
            ?.permissions
            ?.sorted()
            ?: throw InvalidCredentialsException()
        val token = jwtTokenService.issue(userId, permissions)
        return LoginResponse(
            accessToken = token.accessToken,
            tokenType = "Bearer",
            expiresIn = token.expiresIn,
            permissions = permissions,
            user = user.toResponse(),
        )
    }

    private fun assignDefaultRole(userId: Long) {
        val defaultRole = roleRepository.findByKodeSysRole(DEFAULT_ROLE_CODE) ?: return
        userRoleRepository.save(UserRoleEntity(userId = userId, roleId = requireNotNull(defaultRole.id)))
    }

    private fun UserEntity.toResponse() = UserResponse(
        id = requireNotNull(id) { "User yang tersimpan harus memiliki ID" },
        nama = nama,
        email = email,
        username = username,
    )

    companion object {
        private const val DEFAULT_ROLE_CODE = "USER"
    }
}
