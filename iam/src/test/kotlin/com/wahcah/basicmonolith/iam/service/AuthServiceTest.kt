package com.wahcah.basicmonolith.iam.service

import com.wahcah.basicmonolith.common.security.IssuedToken
import com.wahcah.basicmonolith.common.security.JwtTokenService
import com.wahcah.basicmonolith.iam.client.IamAccessClient
import com.wahcah.basicmonolith.iam.client.UserAuthority
import com.wahcah.basicmonolith.iam.entity.UserEntity
import com.wahcah.basicmonolith.iam.exception.InvalidCredentialsException
import com.wahcah.basicmonolith.iam.exception.UserAlreadyExistsException
import com.wahcah.basicmonolith.iam.model.request.LoginRequest
import com.wahcah.basicmonolith.iam.model.request.RegisterRequest
import com.wahcah.basicmonolith.iam.repository.RoleRepository
import com.wahcah.basicmonolith.iam.repository.UserRepository
import com.wahcah.basicmonolith.iam.repository.UserRoleRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.crypto.password.PasswordEncoder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AuthServiceTest {
    private lateinit var userRepository: UserRepository
    private lateinit var passwordEncoder: PasswordEncoder
    private lateinit var roleRepository: RoleRepository
    private lateinit var userRoleRepository: UserRoleRepository
    private lateinit var jwtTokenService: JwtTokenService
    private lateinit var iamAccessClient: IamAccessClient
    private lateinit var authService: AuthService

    @BeforeEach
    fun setUp() {
        userRepository = mock()
        passwordEncoder = mock()
        roleRepository = mock()
        userRoleRepository = mock()
        jwtTokenService = mock()
        iamAccessClient = mock()
        authService = AuthService(
            userRepository,
            passwordEncoder,
            roleRepository,
            userRoleRepository,
            jwtTokenService,
            iamAccessClient,
        )
    }

    @Test
    fun `register menyimpan user dengan data yang dinormalisasi`() {
        val request = RegisterRequest(
            nama = "  Budi Santoso  ",
            email = "  Budi@Example.com ",
            username = " Budi.Santoso ",
            password = "rahasia123",
        )
        whenever(userRepository.existsByEmail("budi@example.com")).thenReturn(false)
        whenever(userRepository.existsByUsername("budi.santoso")).thenReturn(false)
        whenever(passwordEncoder.encode("rahasia123")).thenReturn("hashed-password")
        whenever(userRepository.saveAndFlush(any<UserEntity>())).thenAnswer { invocation ->
            invocation.getArgument<UserEntity>(0).apply { id = 1L }
        }

        val response = authService.register(request)

        val userCaptor = argumentCaptor<UserEntity>()
        verify(userRepository).saveAndFlush(userCaptor.capture())
        assertEquals("Budi Santoso", userCaptor.firstValue.nama)
        assertEquals("budi@example.com", userCaptor.firstValue.email)
        assertEquals("budi.santoso", userCaptor.firstValue.username)
        assertEquals("hashed-password", userCaptor.firstValue.passwordHash)
        assertEquals(1L, response.id)
        assertEquals("budi@example.com", response.email)
    }

    @Test
    fun `register menolak email yang sudah terdaftar`() {
        val request = RegisterRequest(
            nama = "Budi Santoso",
            email = "budi@example.com",
            username = "budi.santoso",
            password = "rahasia123",
        )
        whenever(userRepository.existsByEmail("budi@example.com")).thenReturn(true)

        assertFailsWith<UserAlreadyExistsException> {
            authService.register(request)
        }

        verify(userRepository, never()).saveAndFlush(any())
        verify(passwordEncoder, never()).encode(any())
    }

    @Test
    fun `login mengembalikan user saat kredensial valid`() {
        val user = UserEntity(
            id = 1L,
            nama = "Budi Santoso",
            email = "budi@example.com",
            username = "budi.santoso",
            passwordHash = "hashed-password",
        )
        whenever(userRepository.findByEmailOrUsername("budi.santoso", "budi.santoso")).thenReturn(user)
        whenever(passwordEncoder.matches("rahasia123", "hashed-password")).thenReturn(true)
        val permissions = setOf("iam.role.read", "iam.permission.read")
        whenever(iamAccessClient.findActiveUserAuthority(1L)).thenReturn(UserAuthority(1L, permissions))
        whenever(jwtTokenService.issue(1L, permissions.sorted()))
            .thenReturn(IssuedToken(accessToken = "token-jwt", expiresIn = 3600))

        val response = authService.login(LoginRequest(" Budi.Santoso ", "rahasia123"))

        assertEquals("token-jwt", response.accessToken)
        assertEquals("Bearer", response.tokenType)
        assertEquals(3600L, response.expiresIn)
        assertEquals(permissions.sorted(), response.permissions)
        assertEquals(1L, response.user.id)
        assertEquals("budi.santoso", response.user.username)
        verify(jwtTokenService).issue(1L, permissions.sorted())
    }

    @Test
    fun `login menolak password yang salah`() {
        val user = UserEntity(
            id = 1L,
            nama = "Budi Santoso",
            email = "budi@example.com",
            username = "budi.santoso",
            passwordHash = "hashed-password",
        )
        whenever(userRepository.findByEmailOrUsername("budi.santoso", "budi.santoso")).thenReturn(user)
        whenever(passwordEncoder.matches("salah", "hashed-password")).thenReturn(false)

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("budi.santoso", "salah"))
        }
        verify(iamAccessClient, never()).findActiveUserAuthority(any())
    }
}
