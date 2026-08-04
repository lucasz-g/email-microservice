package br.com.garcia.messaging.user.dto;

import java.util.UUID;

import br.com.garcia.messaging.user.model.UserModel;

public record UserResponseDTO(
    UUID userId, 
    String name, 
    String email
) {

    public static UserResponseDTO fromEntity(UserModel userModel) {
        return new UserResponseDTO(
            userModel.getUserId(),
            userModel.getName(),
            userModel.getEmail()
        );
    }
    
}
