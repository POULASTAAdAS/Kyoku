package com.poulastaa.kyoku.identity.config

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import io.minio.MinioClient
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
@EnableConfigurationProperties(IdentityProperties::class)
class AppConfig {

    @Bean
    fun passwordEncoder(properties: IdentityProperties): PasswordEncoder {
        val strength = properties.bcrypt.strength.coerceIn(10, 12)
        return BCryptPasswordEncoder(strength)
    }

    @Bean
    fun googleIdTokenVerifier(properties: IdentityProperties): GoogleIdTokenVerifier =
        GoogleIdTokenVerifier.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
            .setAudience(listOf(properties.google.clientId))
            .build()

    @Bean
    fun minioClient(properties: IdentityProperties): MinioClient =
        MinioClient.builder()
            .endpoint(properties.minio.endpoint)
            .credentials(properties.minio.accessKey, properties.minio.secretKey)
            .build()
}
