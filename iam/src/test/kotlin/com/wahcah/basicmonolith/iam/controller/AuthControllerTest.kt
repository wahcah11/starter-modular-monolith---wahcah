package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.iam.exception.InvalidCredentialsException
import com.wahcah.basicmonolith.iam.model.request.LoginRequest
import com.wahcah.basicmonolith.iam.model.request.RegisterRequest
import com.wahcah.basicmonolith.iam.model.response.UserResponse
import com.wahcah.basicmonolith.iam.service.AuthService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class AuthControllerTest {
    private lateinit var authService: AuthService
    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        authService = mock()
        mockMvc = MockMvcBuilders.standaloneSetup(AuthController(authService))
            .setControllerAdvice(IamExceptionHandler())
            .build()
    }

    @Test
    fun `register mengembalikan status 201 dan data user`() {
        val request = RegisterRequest(
            nama = "Budi Santoso",
            email = "budi@example.com",
            username = "budi.santoso",
            password = "rahasia123",
        )
        val response = UserResponse(
            id = 1L,
            nama = "Budi Santoso",
            email = "budi@example.com",
            username = "budi.santoso",
        )
        whenever(authService.register(request)).thenReturn(response)

        mockMvc.perform(
            post("/api/iam/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "nama": "Budi Santoso",
                      "email": "budi@example.com",
                      "username": "budi.santoso",
                      "password": "rahasia123"
                    }
                    """.trimIndent(),
                ),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.email").value("budi@example.com"))
            .andExpect(jsonPath("$.username").value("budi.santoso"))
    }

    @Test
    fun `register mengembalikan detail validasi saat request tidak valid`() {
        mockMvc.perform(
            post("/api/iam/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "nama": "",
                      "email": "bukan-email",
                      "username": "ab",
                      "password": "123"
                    }
                    """.trimIndent(),
                ),
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fieldErrors.nama").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists())
            .andExpect(jsonPath("$.fieldErrors.username").exists())
            .andExpect(jsonPath("$.fieldErrors.password").exists())
    }

    @Test
    fun `login mengembalikan status 401 saat kredensial tidak valid`() {
        whenever(authService.login(any<LoginRequest>())).thenThrow(InvalidCredentialsException())

        mockMvc.perform(
            post("/api/iam/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "identifier": "budi.santoso",
                      "password": "salah"
                    }
                    """.trimIndent(),
                ),
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Email/username atau password salah"))
    }
}
