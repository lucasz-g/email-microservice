package br.com.garcia.messaging.user.producer;

import java.util.UUID;

public record EmailEvent(
    UUID userId,
    String mailTo,
    String subject,
    String body
) {
    
}
