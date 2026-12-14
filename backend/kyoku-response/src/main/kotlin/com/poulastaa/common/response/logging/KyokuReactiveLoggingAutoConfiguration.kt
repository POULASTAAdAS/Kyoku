package com.poulastaa.common.response.logging

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(KyokuLoggingProperties::class)
class KyokuReactiveLoggingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    fun reactiveRequestResponseLoggingFilter(
        properties: KyokuLoggingProperties,
    ): ReactiveRequestResponseLoggingFilter = ReactiveRequestResponseLoggingFilter(properties)
}
