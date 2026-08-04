package br.com.garcia.messaging.user.service;

import java.util.List;

import org.springframework.stereotype.Service;

import br.com.garcia.messaging.user.dto.UserRequestDTO;
import br.com.garcia.messaging.user.dto.UserResponseDTO;
import br.com.garcia.messaging.user.model.UserModel;
import br.com.garcia.messaging.user.producer.EmailEvent;
import br.com.garcia.messaging.user.producer.EmailProducer;
import br.com.garcia.messaging.user.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final EmailProducer emailProducer;

    public UserService(UserRepository userRepository, EmailProducer emailProducer) {
        this.userRepository = userRepository;
        this.emailProducer = emailProducer;
    }

    public UserResponseDTO createUser(UserRequestDTO userRequestDto) {

        UserModel savedUser = userRepository.save(userRequestDto.toEntity());

        emailProducer.sendEmailToQueue(
                new EmailEvent(
                        savedUser.getUserId(),
                        savedUser.getEmail(),
                        "Boas vindas",
                        "Olá, " + savedUser.getName() + "! Seja bem vindo ao nosso serviço"));

        return UserResponseDTO.fromEntity(savedUser);
    }

    public List<UserResponseDTO> getUsers() {
        return userRepository.findAll().stream().map(UserResponseDTO::fromEntity).toList(); 
    }

}
