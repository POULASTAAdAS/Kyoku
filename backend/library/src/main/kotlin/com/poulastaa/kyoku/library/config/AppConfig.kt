package com.poulastaa.kyoku.library.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.mongodb.config.EnableMongoAuditing
import org.springframework.web.client.RestClient

@Configuration
@EnableMongoAuditing
@EnableConfigurationProperties(LibraryProperties::class)
class AppConfig {

    @Bean
    fun restClient(): RestClient = RestClient.builder().build()
}
