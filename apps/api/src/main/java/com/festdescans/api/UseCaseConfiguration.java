package com.festdescans.api;

import com.festdescans.api.adapter.out.mailworker.MailWorkerContactNotifier;
import com.festdescans.api.adapter.out.password.Argon2PasswordHasher;
import com.festdescans.api.adapter.out.password.RandomPasswordGenerator;
import com.festdescans.api.adapter.out.filesystem.LocalImageStorage;
import com.festdescans.api.adapter.out.turnstile.TurnstileCaptchaVerifier;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.CaptchaVerifier;
import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.application.port.out.ContactRepository;
import com.festdescans.api.application.port.out.CustomerRepository;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.ImageStorage;
import com.festdescans.api.application.port.out.ImageStorageUnavailableException;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.application.port.out.OrderRepository;
import com.festdescans.api.application.port.out.PasswordHasher;
import com.festdescans.api.application.port.out.ProductRepository;
import com.festdescans.api.application.port.out.TransactionRunner;
import com.festdescans.api.application.service.AdminAuthService;
import com.festdescans.api.application.service.AdminUserService;
import com.festdescans.api.application.service.ContactService;
import com.festdescans.api.application.service.NotificationRecipientService;
import com.festdescans.api.application.service.OrderService;
import com.festdescans.api.application.service.ProductService;
import java.time.Clock;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The application layer has no Spring annotations: its services and the plain-Java adapters are wired here. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({TurnstileProperties.class, MailWorkerProperties.class})
class UseCaseConfiguration {

    private static final Logger log = LoggerFactory.getLogger(UseCaseConfiguration.class);

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordHasher passwordHasher() {
        return new Argon2PasswordHasher();
    }

    @Bean
    CaptchaVerifier captchaVerifier(TurnstileProperties turnstile) {
        TurnstileCaptchaVerifier verifier =
                new TurnstileCaptchaVerifier(turnstile.secretKey(), turnstile.verifyUrl(), turnstile.timeout());
        if (!verifier.enabled()) {
            log.warn("TURNSTILE_SECRET_KEY is not set: the contact form captcha is NOT enforced");
        }
        return verifier;
    }

    /** Without MEDIA_DIR and MEDIA_PUBLIC_URL, uploads answer 503; existing pictures (stored as URLs) keep working. */
    @Bean
    ImageStorage imageStorage(MediaProperties media) {
        if (!media.enabled()) {
            log.warn("MEDIA_DIR and MEDIA_PUBLIC_URL are not both set: product image uploads are DISABLED");
            return new ImageStorage() {
                @Override
                public String store(String key, byte[] content, String mediaType) {
                    throw new ImageStorageUnavailableException();
                }

                @Override
                public void delete(String url) {
                }
            };
        }
        return new LocalImageStorage(media.dir(), media.publicUrl());
    }

    @Bean
    ProductService productService(ProductRepository products, ImageStorage images, IdGenerator ids,
            TransactionRunner tx, Clock clock) {
        return new ProductService(products, images, ids, tx, clock);
    }

    /** Without the mail Worker's url and token, messages are stored but not emailed. Sent on virtual threads. */
    @Bean
    ContactNotifier contactNotifier(MailWorkerProperties mail) {
        if (!mail.enabled()) {
            log.warn("MAIL_WORKER_URL and MAIL_WORKER_TOKEN (32+ characters) are not both set: "
                    + "contact messages are NOT emailed");
            return (contact, recipients) -> { };
        }
        return new MailWorkerContactNotifier(mail.url(), mail.token(), mail.adminUrl(), mail.timeout(),
                Executors.newVirtualThreadPerTaskExecutor());
    }

    @Bean
    ContactService contactService(ContactRepository contacts, CaptchaVerifier captcha,
            NotificationRecipientRepository recipients, ContactNotifier notifier, IdGenerator ids, Clock clock) {
        return new ContactService(contacts, captcha, recipients, notifier, ids, clock);
    }

    @Bean
    NotificationRecipientService notificationRecipientService(NotificationRecipientRepository recipients,
            IdGenerator ids, Clock clock) {
        return new NotificationRecipientService(recipients, ids, clock);
    }

    @Bean
    OrderService orderService(OrderRepository orders, CustomerRepository customers, ProductRepository products,
            IdGenerator ids, TransactionRunner tx, Clock clock) {
        return new OrderService(orders, customers, products, ids, tx, clock);
    }

    @Bean
    AdminAuthService adminAuthService(AdminUserRepository admins, PasswordHasher passwords, Clock clock) {
        return new AdminAuthService(admins, passwords, clock);
    }

    @Bean
    AdminUserService adminUserService(AdminUserRepository admins, PasswordHasher passwords, IdGenerator ids,
            TransactionRunner tx, Clock clock) {
        return new AdminUserService(admins, passwords, new RandomPasswordGenerator(), ids, tx, clock);
    }
}
