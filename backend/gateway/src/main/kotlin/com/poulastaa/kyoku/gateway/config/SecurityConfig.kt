package com.poulastaa.kyoku.gateway.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.common.response.ApiError
import com.poulastaa.common.response.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwtClaimValidator
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.ServerAuthenticationEntryPoint
import reactor.core.publisher.Mono

@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(GatewayProperties::class)
class SecurityConfig {

    @Bean
    fun springSecurityFilterChain(
        http: ServerHttpSecurity,
        jwtDecoder: ReactiveJwtDecoder,
        jwtAuthenticationEntryPoint: ServerAuthenticationEntryPoint,
    ): SecurityWebFilterChain =
        http
            .csrf { it.disable() }
            .authorizeExchange {
                // Deny-by-default: allowlist ONLY explicit public auth & discovery endpoints.
                it.pathMatchers(
                    "/api/v1/identity/auth/login",
                    "/api/v1/identity/auth/signup",
                    "/api/v1/identity/auth/google",
                    "/api/v1/identity/auth/refresh",
                    "/api/v1/identity/auth/forgot-password",
                    "/api/v1/identity/auth/forgot-password/**",
                    "/api/v1/identity/auth/reset-password",
                    "/api/v1/identity/auth/verify-email",
                    "/api/v1/identity/auth/verify-email/state",
                    "/.well-known/jwks.json",
                    "/actuator/health",
                ).permitAll()
                it.anyExchange().authenticated()
            }
            .oauth2ResourceServer { oauth2 ->
                oauth2.jwt { it.jwtDecoder(jwtDecoder) }
                oauth2.authenticationEntryPoint(jwtAuthenticationEntryPoint)
            }
            .build()

    @Bean
    fun jwtDecoder(
        // TODO move from localhost
        @Value("\${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") jwkSetUri: String,
        properties: GatewayProperties,
    ): ReactiveJwtDecoder {
        val decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri)
            .jwsAlgorithm(SignatureAlgorithm.ES256)
            .build()
        val withIssuer = JwtValidators.createDefaultWithIssuer(properties.jwt.issuer)
        val withAudience = JwtClaimValidator<List<String>>("aud") { aud ->
            aud != null && aud.contains(properties.jwt.audience)
        }
        decoder.setJwtValidator(DelegatingOAuth2TokenValidator(withIssuer, withAudience))
        return decoder
    }

    @Bean
    fun jwtAuthenticationEntryPoint(objectMapper: ObjectMapper): ServerAuthenticationEntryPoint =
        ServerAuthenticationEntryPoint { exchange, ex ->
            val isExpired = ex.message?.contains("expired", ignoreCase = true) == true
            val errorCode = if (isExpired) ErrorCode.TOKEN_EXPIRED else ErrorCode.UNAUTHORIZED
            val error = ApiError(
                code = errorCode.name,
                message = if (isExpired) "Access token has expired." else "Authentication is required.",
            )

            val response = exchange.response
            response.statusCode = HttpStatus.UNAUTHORIZED
            response.headers.contentType = MediaType.APPLICATION_JSON
            val bytes = objectMapper.writeValueAsBytes(error)
            response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)))
        }
}
