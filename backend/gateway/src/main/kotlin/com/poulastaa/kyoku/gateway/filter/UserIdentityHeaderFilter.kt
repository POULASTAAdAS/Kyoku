package com.poulastaa.kyoku.gateway.filter

import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.core.Ordered
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

/**
 * Strips any client-supplied `X-User-*` headers to prevent spoofing/IDOR,
 * then injects the trusted `X-User-Id` header from the verified JWT's `sub` claim.
 */
@Component
class UserIdentityHeaderFilter : GlobalFilter, Ordered {

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE + 10

    override fun filter(
        exchange: ServerWebExchange,
        chain: GatewayFilterChain,
    ): Mono<Void> {
        val sanitizedRequest = exchange.request.mutate()
            .headers { headers ->
                headers.keys
                    .filter { it.startsWith("X-User-", ignoreCase = true) }
                    .forEach { headers.remove(it) }
            }
            .build()

        val sanitizedExchange = exchange.mutate().request(sanitizedRequest).build()

        return exchange.getPrincipal<JwtAuthenticationToken>()
            .map { auth ->
                val withUserId = sanitizedExchange.request.mutate()
                    .header("X-User-Id", auth.token.subject)
                    .build()
                sanitizedExchange.mutate().request(withUserId).build()
            }
            .defaultIfEmpty(sanitizedExchange)
            .flatMap { chain.filter(it) }
    }
}
