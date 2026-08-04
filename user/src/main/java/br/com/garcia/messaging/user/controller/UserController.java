package br.com.garcia.messaging.user.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.garcia.messaging.user.dto.UserRequestDTO;
import br.com.garcia.messaging.user.dto.UserResponseDTO;
import br.com.garcia.messaging.user.service.UserService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping()
    public ResponseEntity<List<UserResponseDTO>> getUsers() {
        return ResponseEntity.ok(userService.getUsers());
    }

    @PostMapping("/create-user")
    public ResponseEntity<UserResponseDTO> createUser(
        @Valid @RequestBody UserRequestDTO userRequestDto) {
            try {
            UserResponseDTO userResponse = userService.createUser(userRequestDto);
            return ResponseEntity.created(null).body(userResponse);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}