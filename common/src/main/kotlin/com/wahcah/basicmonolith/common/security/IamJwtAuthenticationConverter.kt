package com.wahcah.basicmonolith.common.security

import com.wahcah.basicmonolith.iam.client.IamAccessClient
import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException

class IamJwtAuthenticationConverter(
    private val iamAccessClient: IamAccessClient,
) : Converter<Jwt, AbstractAuthenticationToken> {
    override fun convert(source: Jwt): AbstractAuthenticationToken {
        val userId = source.subject?.toLongOrNull()
            ?: throw InvalidBearerTokenException("Token tidak valid")
        val userAuthority = iamAccessClient.findActiveUserAuthority(userId)
            ?: throw InvalidBearerTokenException("User tidak ditemukan atau nonaktif")

        val authorities = userAuthority.permissions.map { SimpleGrantedAuthority(it) }
        return JwtAuthenticationToken(source, authorities, userId.toString())
    }
}
