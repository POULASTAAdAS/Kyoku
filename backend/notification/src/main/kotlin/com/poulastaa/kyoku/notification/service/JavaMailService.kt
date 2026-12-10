package com.poulastaa.kyoku.notification.service

import com.poulastaa.kyoku.notification.config.NotificationProperties
import com.poulastaa.kyoku.notification.utils.DebugUtils
import org.springframework.mail.MailException
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service

@Service
class JavaMailService(
    private val mailSender: JavaMailSender,
    private val properties: NotificationProperties,
) {
    /**
     * Sends an HTML email. Intentionally rethrows [MailException] so Spring AMQP retries
     * transient SMTP failures and routes exhausted messages to the Dead-Letter Queue (DLQ)
     * instead of silently ACKing lost emails.
     */
    fun sendHtml(to: String, subject: String, htmlBody: String) {
        try {
            val message = mailSender.createMimeMessage()
            MimeMessageHelper(message, true, "UTF-8").apply {
                setFrom(properties.mail.from)
                setTo(to)
                setSubject(subject)
                setText(htmlBody, true)
            }
            mailSender.send(message)
            DebugUtils.d("Email sent to=$to subject='$subject'")
        } catch (ex: MailException) {
            DebugUtils.e("SMTP send failed for to=$to: ${ex.message}", ex)
            throw ex
        }
    }
}
