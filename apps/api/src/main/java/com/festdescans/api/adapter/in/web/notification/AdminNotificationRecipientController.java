package com.festdescans.api.adapter.in.web.notification;

import com.festdescans.api.application.port.in.ManageNotificationRecipientsUseCase;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Email addresses that receive every contact form message. A short list: not paginated. */
@RestController
@RequestMapping("/api/admin/notification-recipients")
class AdminNotificationRecipientController {

    private final ManageNotificationRecipientsUseCase recipients;

    AdminNotificationRecipientController(ManageNotificationRecipientsUseCase recipients) {
        this.recipients = recipients;
    }

    @GetMapping
    List<RecipientResponse> list() {
        return recipients.listRecipients().stream().map(RecipientResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RecipientResponse add(@RequestBody @Valid AddRecipientRequest body) {
        return RecipientResponse.from(recipients.addRecipient(body.email()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable String id) {
        recipients.removeRecipient(id);
    }
}
