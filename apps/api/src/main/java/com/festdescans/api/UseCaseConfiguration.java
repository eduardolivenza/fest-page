package com.festdescans.api;

import com.festdescans.api.adapter.out.mail.MailContactNotifier;
import com.festdescans.api.adapter.out.password.Argon2PasswordHasher;
import com.festdescans.api.adapter.out.turnstile.TurnstileCaptchaVerifier;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.CaptchaVerifier;
import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.application.port.out.ContactRepository;
import com.festdescans.api.application.port.out.CustomerRepository;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.application.port.out.OrderRepository;
import com.festdescans.api.application.port.out.PasswordVerifier;
import com.festdescans.api.application.port.out.ProductRepository;
import com.festdescans.api.application.port.out.TransactionRunner;
import com.festdescans.api.application.service.AdminAuthService;
import com.festdescans.api.application.service.ContactService;
import com.festdescans.api.application.service.NotificationRecipientService;
import com.festdescans.api.application.service.OrderService;
import com.festdescans.api.application.service.ProductService;
import java.time.Clock;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;

/** The application layer has no Spring annotations: its services and the plain-Java adapters are wired here. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({TurnstileProperties.class, ContactMailProperties.class})
class UseCaseConfiguration {

    private static final Logger log = LoggerFactory.getLogger(UseCaseConfiguration.class);

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordVerifier passwordVerifier() {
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

    @Bean
    ProductService productService(ProductRepository products, IdGenerator ids, TransactionRunner tx, Clock clock) {
        return new ProductService(products, ids, tx, clock);
    }

    /**
     * Spring Boot only creates a {@link JavaMailSender} when SPRING_MAIL_HOST is set: without it, messages are
     * stored but not forwarded. Sending runs on virtual threads, off the visitor's request.
     */
    @Bean
    ContactNotifier contactNotifier(ObjectProvider<JavaMailSender> mailSender, ContactMailProperties mail,
            Environment env) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String from = mail.from().isEmpty() ? env.getProperty("spring.mail.username", "").strip() : mail.from();
        if (sender == null || from.isEmpty()) {
            log.warn("SPRING_MAIL_HOST and MAIL_FROM (or SPRING_MAIL_USERNAME) are not both set: "
                    + "contact messages are NOT forwarded by email");
            return (contact, recipients) -> { };
        }
        return new MailContactNotifier(sender, from, mail.adminUrl(), Executors.newVirtualThreadPerTaskExecutor());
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
    AdminAuthService adminAuthService(AdminUserRepository admins, PasswordVerifier passwords) {
        return new AdminAuthService(admins, passwords);
    }
}
