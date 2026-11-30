package com.festdescans.api;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Contact messages are emailed through the mail Worker (apps/mail-worker). Without both url and token nothing is
 * sent (local dev, or before the SealedSecret exists).
 *
 * @param url      env MAIL_WORKER_URL, e.g. https://mailer.festdescans.com
 * @param token    env MAIL_WORKER_TOKEN, the Worker's API_TOKEN (at least 32 characters)
 * @param adminUrl env ADMIN_URL, for the back-office link in the email
 */
@ConfigurationProperties("festpage.mail-worker")
record MailWorkerProperties(URI url, String token, String adminUrl, @DefaultValue("10s") Duration timeout) {

    MailWorkerProperties {
        token = token == null ? "" : token.strip();
        adminUrl = adminUrl == null ? "" : adminUrl.strip().replaceAll("/+$", "");
    }

    boolean enabled() {
        return url != null && !url.toString().isBlank() && token.length() >= 32;
    }
}
