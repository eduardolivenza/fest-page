package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.contact.ContactRequest;
import java.util.List;

/** Forwards a contact form message to the shop's staff (by email). */
@FunctionalInterface
public interface ContactNotifier {

    /**
     * Best effort: may deliver asynchronously, and a delivery failure must not undo the stored message.
     *
     * @param recipients email addresses, never empty
     */
    void contactReceived(ContactRequest contact, List<String> recipients);
}
