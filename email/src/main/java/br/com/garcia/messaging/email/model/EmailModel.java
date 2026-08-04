package br.com.garcia.messaging.email.model;

import java.time.LocalDateTime;
import java.util.UUID;

import br.com.garcia.messaging.email.enums.EmailStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tb_email")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmailModel {
    
    private final long serialVersionUID = 1L; 
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private UUID emailId; 
    private UUID userId; 
    private String emailTo; 
    private String emailFrom;
    private String emailSubject;
    @Column(columnDefinition = "BODY")
    private String emailBody; 
    private LocalDateTime emailSentDateTime; 
    private EmailStatus emailStatus; 

}
