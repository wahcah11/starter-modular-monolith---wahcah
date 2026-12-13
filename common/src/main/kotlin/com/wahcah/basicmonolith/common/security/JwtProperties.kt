package com.wahcah.basicmonolith.common.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "jwt")
data class JwtProperties(
    val secret: String,
    val expiration: Duration = Duration.ofHours(1),
) {
    init {
        require(secret.toByteArray().size >= 32) { "jwt.secret minimal 32 byte untuk HS256" }
    }
}
