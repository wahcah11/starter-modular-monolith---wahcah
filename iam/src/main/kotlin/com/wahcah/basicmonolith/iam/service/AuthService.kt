package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.iam.entity.UserEntity
import com.wahcah.basicmonolith.iam.exception.InvalidCredentialsException
import com.wahcah.basicmonolith.iam.exception.UserAlreadyExistsException
import com.wahcah.basicmonolith.iam.model.request.LoginRequest
import com.wahcah.basicmonolith.iam.model.request.RegisterRequest
import com.wahcah.basicmonolith.iam.model.response.UserResponse
import com.wahcah.basicmonolith.iam.repository.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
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

        return try {
            userRepository.saveAndFlush(user).toResponse()
        } catch (_: DataIntegrityViolationException) {
            throw UserAlreadyExistsException()
        }
    }

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): UserResponse {
        val identifier = request.identifier.trim().lowercase(Locale.ROOT)
        val user = userRepository.findByEmailOrUsername(identifier, identifier)
            ?: throw InvalidCredentialsException()

        if (!passwordEncoder.matches(request.password, user.passwordHash) || !user.isActive) {
            throw InvalidCredentialsException()
        }

        return user.toResponse()
    }

    private fun UserEntity.toResponse() = UserResponse(
        id = requireNotNull(id) { "User yang tersimpan harus memiliki ID" },
        nama = nama,
        email = email,
        username = username,
    )
}
