package com.wahcah.basicmonolith.common.security

import com.wahcah.basicmonolith.iam.client.IamAccessClient
import com.wahcah.basicmonolith.iam.client.UserAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IamJwtAuthenticationConverterTest {
    @Test
    fun `convert memakai permissions dari claim token`() {
        val converter = IamJwtAuthenticationConverter(
            iamAccessClient = object : IamAccessClient {
                override fun findActiveUserAuthority(userId: Long) =
                    UserAuthority(userId = userId, permissions = setOf("permission.current"))
            },
        )
        val token = jwt(subject = "42", permissions = listOf("permission.in.token"))

        val authentication = converter.convert(token)

        assertEquals("42", authentication.name)
        assertEquals(listOf("permission.in.token"), authentication.authorities.map { it.authority })
    }

    @Test
    fun `convert menolak user yang tidak aktif`() {
        val converter = IamJwtAuthenticationConverter(
            iamAccessClient = object : IamAccessClient {
                override fun findActiveUserAuthority(userId: Long): UserAuthority? = null
            },
        )

        assertFailsWith<InvalidBearerTokenException> {
            converter.convert(jwt(subject = "42", permissions = listOf("permission.read")))
        }
    }

    private fun jwt(subject: String, permissions: List<String>) = Jwt.withTokenValue("test-token")
        .header("alg", "HS256")
        .subject(subject)
        .claim("permissions", permissions)
        .issuedAt(Instant.parse("2026-01-01T00:00:00Z"))
        .expiresAt(Instant.parse("2027-01-01T00:00:00Z"))
        .build()
}
