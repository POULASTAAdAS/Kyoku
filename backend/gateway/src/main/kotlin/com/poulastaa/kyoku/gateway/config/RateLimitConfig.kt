package com.poulastaa.kyoku.gateway.config

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import reactor.core.publisher.Mono

@Configuration
class RateLimitConfig {
    @Bean
    fun userOrIpKeyResolver(): KeyResolver = KeyResolver { exchange ->
        exchange.getPrincipal<JwtAuthenticationToken>()
            .map { principal -> "gw:user:${principal.token.subject}" }
            .switchIfEmpty(
                Mono.fromSupplier {
                    val ip = exchange.request.remoteAddress?.address?.hostAddress ?: "unknown"
                    "gw:ip:$ip"
                }
            )
    }
}
