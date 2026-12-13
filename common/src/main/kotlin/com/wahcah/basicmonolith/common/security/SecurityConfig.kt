package com.wahcah.basicmonolith.common.security

import com.wahcah.basicmonolith.iam.client.IamAccessClient
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.web.SecurityFilterChain
import com.nimbusds.jose.jwk.source.ImmutableSecret
import javax.crypto.spec.SecretKeySpec

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties::class)
class SecurityConfig {
    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        publicEndpointAuthorizationManager: PublicEndpointAuthorizationManager,
        iamAccessClient: IamAccessClient,
        authenticationEntryPoint: ApiAuthenticationEntryPoint,
        accessDeniedHandler: ApiAccessDeniedHandler,
    ): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers("/error", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                it.anyRequest().access(publicEndpointAuthorizationManager)
            }
            .oauth2ResourceServer {
                it.authenticationEntryPoint(authenticationEntryPoint)
                it.jwt { jwt -> jwt.jwtAuthenticationConverter(IamJwtAuthenticationConverter(iamAccessClient)) }
            }
            .exceptionHandling {
                it.authenticationEntryPoint(authenticationEntryPoint)
                it.accessDeniedHandler(accessDeniedHandler)
            }

        return http.build()
    }

    @Bean
    fun jwtEncoder(jwtProperties: JwtProperties): JwtEncoder =
        NimbusJwtEncoder(ImmutableSecret(secretKey(jwtProperties)))

    @Bean
    fun jwtDecoder(jwtProperties: JwtProperties): JwtDecoder =
        NimbusJwtDecoder.withSecretKey(secretKey(jwtProperties))
            .macAlgorithm(MacAlgorithm.HS256)
            .build()

    private fun secretKey(jwtProperties: JwtProperties) =
        SecretKeySpec(jwtProperties.secret.toByteArray(), "HmacSHA256")
}
