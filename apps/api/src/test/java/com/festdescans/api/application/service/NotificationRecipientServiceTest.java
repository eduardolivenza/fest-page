package com.festdescans.api.application.service;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.festdescans.api.application.fakes.InMemoryDatabase;
import com.festdescans.api.application.fakes.MutableClock;
import com.festdescans.api.application.fakes.SequentialIdGenerator;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.notification.RecipientAlreadyExistsException;
import com.festdescans.api.domain.shared.NotFoundException;
import org.junit.jupiter.api.Test;

class NotificationRecipientServiceTest {

    private final InMemoryDatabase db = new InMemoryDatabase();
    private final MutableClock clock = new MutableClock(T0);
    private final NotificationRecipientService service =
            new NotificationRecipientService(db.recipientRepository, new SequentialIdGenerator(), clock);

    @Test
    void addsANormalizedAddress() {
        NotificationRecipient added = service.addRecipient("  Botiga@FestDescans.com ");

        assertThat(added).isEqualTo(new NotificationRecipient("id-1", "botiga@festdescans.com", T0));
        assertThat(db.recipients).containsKey("id-1");
    }

    @Test
    void rejectsTheSameAddressTwiceWhateverItsCase() {
        service.addRecipient("botiga@festdescans.com");

        assertThatThrownBy(() -> service.addRecipient("BOTIGA@festdescans.com"))
                .isInstanceOf(RecipientAlreadyExistsException.class);
        assertThat(db.recipients).hasSize(1);
    }

    @Test
    void listsOldestFirstAndRemoves() {
        service.addRecipient("a@festdescans.com");
        clock.advance(java.time.Duration.ofSeconds(1));
        service.addRecipient("b@festdescans.com");

        assertThat(service.listRecipients()).extracting(NotificationRecipient::email)
                .containsExactly("a@festdescans.com", "b@festdescans.com");

        service.removeRecipient("id-1");

        assertThat(service.listRecipients()).extracting(NotificationRecipient::id).containsExactly("id-2");
        assertThatThrownBy(() -> service.removeRecipient("id-1")).isInstanceOf(NotFoundException.class);
    }
}
