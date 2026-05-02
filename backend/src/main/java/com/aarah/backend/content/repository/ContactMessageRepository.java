package com.aarah.backend.content.repository;

import com.aarah.backend.content.entity.ContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Contact message persistence.
 */
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
}
