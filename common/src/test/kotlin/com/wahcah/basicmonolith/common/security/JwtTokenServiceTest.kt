package com.wahcah.basicmonolith.common.security

import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class JwtTokenServiceTest {
    @Test
    fun `issue memasukkan permissions ke claims JWT`() {
        val encoder = CapturingJwtEncoder()
        val service = JwtTokenService(
            jwtEncoder = encoder,
            jwtProperties = JwtProperties(
                secret = "01234567890123456789012345678901",
                expiration = Duration.ofHours(1),
            ),
        )
        val permissions = listOf("iam.permission.read", "iam.role.read")

        val token = service.issue(userId = 42L, permissions = permissions)

        assertEquals("encoded-token", token.accessToken)
        assertEquals(permissions, encoder.claims?.claims?.get("permissions"))
        assertEquals("42", encoder.claims?.subject)
    }

    private class CapturingJwtEncoder : JwtEncoder {
        var claims: JwtClaimsSet? = null

        override fun encode(parameters: JwtEncoderParameters): Jwt {
            claims = parameters.claims
            return Jwt.withTokenValue("encoded-token")
                .header("alg", "HS256")
                .issuedAt(requireNotNull(parameters.claims.issuedAt))
                .expiresAt(requireNotNull(parameters.claims.expiresAt))
                .build()
        }
    }
}
