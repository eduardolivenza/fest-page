package com.festdescans.api;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Forwarding of contact form messages by email. The SMTP server itself is Spring Boot's {@code spring.mail.*}
 * (env SPRING_MAIL_HOST, _PORT, _USERNAME, _PASSWORD): without SPRING_MAIL_HOST nothing is sent.
 *
 * @param from     env MAIL_FROM, the sender address; empty means SPRING_MAIL_USERNAME
 * @param adminUrl env ADMIN_URL, for the back-office link in the email
 */
@ConfigurationProperties("festpage.mail")
record ContactMailProperties(String from, String adminUrl) {

    ContactMailProperties {
        from = from == null ? "" : from.strip();
        adminUrl = adminUrl == null ? "" : adminUrl.strip().replaceAll("/+$", "");
    }
}
