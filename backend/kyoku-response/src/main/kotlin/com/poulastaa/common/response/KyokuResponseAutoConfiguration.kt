package com.poulastaa.common.response

import com.poulastaa.common.response.logging.KyokuLoggingProperties
import com.poulastaa.common.response.logging.ServletRequestResponseLoggingFilter
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(KyokuLoggingProperties::class)
class KyokuResponseAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    fun globalExceptionHandler(): GlobalExceptionHandler = GlobalExceptionHandler()

    @Bean
    @ConditionalOnMissingBean
    fun servletRequestResponseLoggingFilter(
        properties: KyokuLoggingProperties,
    ): ServletRequestResponseLoggingFilter = ServletRequestResponseLoggingFilter(properties)
}
