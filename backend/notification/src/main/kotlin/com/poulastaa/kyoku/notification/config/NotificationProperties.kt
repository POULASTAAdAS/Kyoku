package com.poulastaa.kyoku.notification.config

import com.poulastaa.kyoku.notification.utils.SocialLinks
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "notification")
data class NotificationProperties(
    @field:Valid val mail: MailProperties,
    @field:Valid val social: SocialProperties,
) {
    data class MailProperties(
        @field:NotBlank @field:Email val from: String,
        @field:NotBlank @field:Email val devMail: String,
        @field:NotBlank val appUrl: String,
        @field:NotBlank val verificationLinkExpiration: String,
        @field:NotBlank val passwordResetCodeExpiration: String,
    )

    data class SocialProperties(
        @field:NotBlank val twitter: String,
        @field:NotBlank val linkedin: String,
        @field:NotBlank val medium: String,
        @field:NotBlank val github: String,
    ) {
        fun toSocialLinks(): SocialLinks = SocialLinks(
            twitter = twitter,
            linkedin = linkedin,
            medium = medium,
            github = github,
        )
    }
}
