package com.wahcah.basicmonolith.common.security

import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class JwtTokenService(
    private val jwtEncoder: JwtEncoder,
    private val jwtProperties: JwtProperties,
) {
    fun issue(userId: Long, permissions: List<String>): IssuedToken {
        val now = Instant.now()
        val claims = JwtClaimsSet.builder()
            .subject(userId.toString())
            .claim("permissions", permissions)
            .issuedAt(now)
            .expiresAt(now.plus(jwtProperties.expiration))
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()

        val token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return IssuedToken(accessToken = token, expiresIn = jwtProperties.expiration.seconds)
    }
}

data class IssuedToken(
    val accessToken: String,
    val expiresIn: Long,
)
