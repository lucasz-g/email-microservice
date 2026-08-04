package br.com.garcia.messaging.user.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.garcia.messaging.user.model.UserModel;

public interface UserRepository extends JpaRepository<UserModel, UUID> {
    
}
