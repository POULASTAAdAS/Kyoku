package com.poulastaa.kyoku.notification.config

import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.MessageConverter
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(NotificationProperties::class)
class RabbitQueues {

    companion object {
        const val NOTIFICATION_EXCHANGE = "kyoku.notification.exchange"
        const val EMAIL_QUEUE = "kyoku.notification.email.queue"
        const val EMAIL_ROUTING_KEY = "notification.email"

        const val NOTIFICATION_DLX = "kyoku.notification.dlx"
        const val EMAIL_DLQ = "kyoku.notification.email.dlq"
        const val EMAIL_DLQ_ROUTING_KEY = "notification.email.dead"
    }

    @Bean
    fun notificationExchange(): DirectExchange = DirectExchange(NOTIFICATION_EXCHANGE, true, false)

    @Bean
    fun notificationDlx(): DirectExchange = DirectExchange(NOTIFICATION_DLX, true, false)

    @Bean
    fun emailQueue(): Queue = QueueBuilder.durable(EMAIL_QUEUE)
        .withArgument("x-dead-letter-exchange", NOTIFICATION_DLX)
        .withArgument("x-dead-letter-routing-key", EMAIL_DLQ_ROUTING_KEY)
        .build()

    @Bean
    fun emailDlq(): Queue = QueueBuilder.durable(EMAIL_DLQ).build()

    @Bean
    fun emailBinding(
        emailQueue: Queue,
        notificationExchange: DirectExchange,
    ): Binding = BindingBuilder.bind(emailQueue).to(notificationExchange).with(EMAIL_ROUTING_KEY)

    @Bean
    fun emailDlqBinding(
        emailDlq: Queue,
        notificationDlx: DirectExchange,
    ): Binding = BindingBuilder.bind(emailDlq).to(notificationDlx).with(EMAIL_DLQ_ROUTING_KEY)

    @Bean
    fun rabbitMessageConverter(): MessageConverter {
        val typeMapper = DefaultJackson2JavaTypeMapper().apply {
            typePrecedence = Jackson2JavaTypeMapper.TypePrecedence.INFERRED
        }

        return Jackson2JsonMessageConverter().apply {
            javaTypeMapper = typeMapper
        }
    }
}
