package com.poulastaa.kyoku.identity.service

import com.poulastaa.kyoku.identity.config.RabbitQueues
import com.poulastaa.kyoku.identity.model.dto.NotificationPayload
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Service

@Service
class NotificationService(
    private val rabbitTemplate: RabbitTemplate,
) {
    fun publish(payload: NotificationPayload) {
        rabbitTemplate.convertAndSend(
            RabbitQueues.NOTIFICATION_EXCHANGE,
            RabbitQueues.EMAIL_ROUTING_KEY,
            payload,
        )
    }
}
