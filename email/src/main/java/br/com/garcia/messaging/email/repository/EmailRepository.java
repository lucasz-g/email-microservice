package br.com.garcia.messaging.email.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.garcia.messaging.email.model.EmailModel;

public interface EmailRepository extends JpaRepository<EmailModel, UUID> {

}
