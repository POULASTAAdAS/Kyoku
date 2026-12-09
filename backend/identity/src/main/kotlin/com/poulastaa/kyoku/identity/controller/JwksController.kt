package com.poulastaa.kyoku.identity.controller

import com.poulastaa.kyoku.identity.model.Endpoints
import com.poulastaa.kyoku.identity.service.JWTService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class JwksController(
    private val jwtService: JWTService,
) {
    @GetMapping(Endpoints.JWKS)
    fun jwks(): Map<String, Any> = jwtService.getJwks()
}
