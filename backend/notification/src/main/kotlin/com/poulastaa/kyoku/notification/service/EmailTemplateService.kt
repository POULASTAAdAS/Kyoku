package com.poulastaa.kyoku.notification.service

import com.poulastaa.kyoku.notification.config.NotificationProperties
import com.poulastaa.kyoku.notification.model.dto.NotificationPayload
import com.poulastaa.kyoku.notification.model.dto.NotificationType
import com.poulastaa.kyoku.notification.utils.generateForgotPasswordMailContent
import com.poulastaa.kyoku.notification.utils.generateVerificationMailContent
import com.poulastaa.kyoku.notification.utils.generateWelcomeBackContent
import com.poulastaa.kyoku.notification.utils.generateWelcomeMailContent
import org.springframework.stereotype.Service
import org.springframework.web.util.HtmlUtils

data class RenderedEmail(
    val subject: String,
    val htmlBody: String,
)

@Service
class EmailTemplateService(
    private val properties: NotificationProperties,
) {
    fun render(payload: NotificationPayload): RenderedEmail {
        val safeUsername = HtmlUtils.htmlEscape(payload.username)
        val safeDevMail = HtmlUtils.htmlEscape(properties.mail.devMail)
        val socialLinks = properties.social.toSocialLinks()

        return when (payload.type) {
            NotificationType.VERIFY_EMAIL -> {
                val safeUrl = HtmlUtils.htmlEscape(
                    requireNotNull(payload.verificationUrl?.takeIf { it.isNotBlank() }) {
                        "verificationUrl is required for VERIFY_EMAIL"
                    }
                )
                RenderedEmail(
                    subject = "Verify Your Email Address - Kyoku",
                    htmlBody = generateVerificationMailContent(
                        verificationUrl = safeUrl,
                        username = safeUsername,
                        devMail = safeDevMail,
                        socialLinks = socialLinks,
                        verificationLinkExpiration = HtmlUtils.htmlEscape(properties.mail.verificationLinkExpiration),
                    ),
                )
            }

            NotificationType.FORGOT_PASSWORD_OTP -> {
                val safeCode = HtmlUtils.htmlEscape(
                    requireNotNull(payload.code?.takeIf { it.isNotBlank() }) {
                        "code is required for FORGOT_PASSWORD_OTP"
                    }
                )
                RenderedEmail(
                    subject = "Password Reset Request - Kyoku",
                    htmlBody = generateForgotPasswordMailContent(
                        code = safeCode,
                        username = safeUsername,
                        devMail = safeDevMail,
                        socialLinks = socialLinks,
                        passwordResetCodeExpiration = HtmlUtils.htmlEscape(properties.mail.passwordResetCodeExpiration),
                    ),
                )
            }

            NotificationType.WELCOME -> RenderedEmail(
                subject = "Welcome to Kyoku - Let the Music Begin!",
                htmlBody = generateWelcomeMailContent(
                    username = safeUsername,
                    devMail = safeDevMail,
                    socialLinks = socialLinks,
                    appUrl = HtmlUtils.htmlEscape(properties.mail.appUrl),
                ),
            )

            NotificationType.WELCOME_BACK -> RenderedEmail(
                subject = "Welcome Back to Kyoku!",
                htmlBody = generateWelcomeBackContent(
                    devMail = safeDevMail,
                    username = safeUsername,
                    // TODO: Pass real user stats (allLibrarySongs, playlist, totalHour) from library service later.
                    allLibrarySongs = 0,
                    playlist = 0,
                    totalHour = 0,
                    socialLinks = socialLinks,
                    appUrl = HtmlUtils.htmlEscape(properties.mail.appUrl),
                ),
            )
        }
    }
}
