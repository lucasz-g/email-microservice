package br.com.garcia.messaging.email.dto;

import java.util.UUID;

public record EmailDto(
    UUID id,  
    String subject, 
    String body
) { 
    
}
