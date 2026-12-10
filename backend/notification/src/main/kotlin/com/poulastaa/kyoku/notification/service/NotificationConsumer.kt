package com.poulastaa.kyoku.notification.service

import com.poulastaa.kyoku.notification.config.RabbitQueues
import com.poulastaa.kyoku.notification.model.dto.NotificationPayload
import com.poulastaa.kyoku.notification.utils.DebugUtils
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Service

@Service
class NotificationConsumer(
    private val templateService: EmailTemplateService,
    private val mailService: JavaMailService,
) {
    @RabbitListener(queues = [RabbitQueues.EMAIL_QUEUE])
    fun handleEmailNotification(payload: NotificationPayload) {
        DebugUtils.d("Received notification type=${payload.type} for email=${payload.email}")
        val rendered = templateService.render(payload)
        mailService.sendHtml(
            to = payload.email,
            subject = rendered.subject,
            htmlBody = rendered.htmlBody,
        )
    }
}
