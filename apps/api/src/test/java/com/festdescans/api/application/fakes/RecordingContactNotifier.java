package com.festdescans.api.application.fakes;

import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.domain.contact.ContactRequest;
import java.util.ArrayList;
import java.util.List;

/** Records every forwarded message; can be told to fail like an unreachable mail Worker. */
public final class RecordingContactNotifier implements ContactNotifier {

    public record Sent(ContactRequest contact, List<String> recipients) {
    }

    private final List<Sent> sent = new ArrayList<>();
    private RuntimeException failure;

    @Override
    public synchronized void contactReceived(ContactRequest contact, List<String> recipients) {
        if (failure != null) {
            throw failure;
        }
        sent.add(new Sent(contact, List.copyOf(recipients)));
    }

    public synchronized void failWith(RuntimeException e) {
        this.failure = e;
    }

    public synchronized List<Sent> sent() {
        return List.copyOf(sent);
    }

    public synchronized void reset() {
        sent.clear();
        failure = null;
    }
}
