package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.CaptchaFailedException;
import com.festdescans.api.application.port.in.ManageContactsUseCase;
import com.festdescans.api.application.port.in.SubmitContactUseCase;
import com.festdescans.api.application.port.out.CaptchaVerifier;
import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.application.port.out.ContactRepository;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.domain.contact.ContactMessage;
import com.festdescans.api.domain.contact.ContactRequest;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.shared.NotFoundException;
import com.festdescans.api.domain.shared.Page;
import com.festdescans.api.domain.shared.PageRequest;
import java.time.Clock;
import java.util.List;

public final class ContactService implements SubmitContactUseCase, ManageContactsUseCase {

    // java.lang.System.Logger keeps the core framework-free; Spring Boot routes it to the app's logging.
    private static final System.Logger log = System.getLogger(ContactService.class.getName());

    private final ContactRepository contacts;
    private final CaptchaVerifier captcha;
    private final NotificationRecipientRepository recipients;
    private final ContactNotifier notifier;
    private final IdGenerator ids;
    private final Clock clock;

    public ContactService(ContactRepository contacts, CaptchaVerifier captcha,
            NotificationRecipientRepository recipients, ContactNotifier notifier, IdGenerator ids, Clock clock) {
        this.contacts = contacts;
        this.captcha = captcha;
        this.recipients = recipients;
        this.notifier = notifier;
        this.ids = ids;
        this.clock = clock;
    }

    @Override
    public ContactRequest submitContact(ContactMessage message, String captchaToken, String visitorIp) {
        if (!captcha.verify(captchaToken, visitorIp)) {
            throw new CaptchaFailedException();
        }
        // The token is only used for the check above: it is never stored.
        ContactRequest saved = contacts.save(ContactRequest.receive(ids.newId(), message, Timestamps.now(clock)));
        forward(saved);
        return saved;
    }

    /** The message is already stored (and visible in the back office): forwarding it must never fail the request. */
    private void forward(ContactRequest contact) {
        try {
            List<String> emails = recipients.findAll().stream().map(NotificationRecipient::email).toList();
            if (!emails.isEmpty()) {
                notifier.contactReceived(contact, emails);
            }
        } catch (RuntimeException e) {
            // No personal data in the log: only the message id.
            log.log(System.Logger.Level.WARNING, "Could not forward contact message " + contact.id(), e);
        }
    }

    @Override
    public Page<ContactRequest> listContacts(Boolean read, PageRequest page) {
        return contacts.findPage(read, page);
    }

    @Override
    public ContactRequest markContactRead(String id) {
        ContactRequest contact = contacts.findById(id).orElseThrow(() -> new NotFoundException("Contact", id));
        return contacts.save(contact.markRead());
    }

    @Override
    public void deleteContact(String id) {
        if (!contacts.deleteById(id)) {
            throw new NotFoundException("Contact", id);
        }
    }
}
