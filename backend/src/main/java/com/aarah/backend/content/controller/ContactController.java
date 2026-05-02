package com.aarah.backend.content.controller;

import com.aarah.backend.content.dto.ContactRequest;
import com.aarah.backend.content.entity.ContactMessage;
import com.aarah.backend.content.repository.ContactMessageRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * Public contact form endpoint.
 */
@RestController
public class ContactController {

    private final ContactMessageRepository contactMessageRepository;

    public ContactController(ContactMessageRepository contactMessageRepository) {
        this.contactMessageRepository = contactMessageRepository;
    }

    /**
     * Saves contact form request.
     *
     * @param request contact payload
     */
    @PostMapping("/api/contact")
    @Transactional
    public void contact(@Valid @RequestBody ContactRequest request) {
        ContactMessage m = new ContactMessage();
        m.setName(request.getName().trim());
        m.setEmail(request.getEmail().trim().toLowerCase());
        m.setMessage(request.getMessage().trim());
        contactMessageRepository.save(m);
    }
}
