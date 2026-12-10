package com.poulastaa.kyoku.catalog.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(CatalogProperties::class)
class AppConfig
