package com.poulastaa.kyoku.identity.config

import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.MessageConverter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RabbitQueues {

    companion object {
        const val NOTIFICATION_EXCHANGE = "kyoku.notification.exchange"
        const val EMAIL_QUEUE = "kyoku.notification.email.queue"
        const val EMAIL_ROUTING_KEY = "notification.email"
    }

    @Bean
    fun notificationExchange(): DirectExchange = DirectExchange(NOTIFICATION_EXCHANGE, true, false)

    @Bean
    fun emailQueue(): Queue = Queue(EMAIL_QUEUE, true)

    @Bean
    fun emailBinding(emailQueue: Queue, notificationExchange: DirectExchange): Binding =
        BindingBuilder.bind(emailQueue).to(notificationExchange).with(EMAIL_ROUTING_KEY)

    @Bean
    fun rabbitMessageConverter(): MessageConverter = Jackson2JsonMessageConverter()
}
