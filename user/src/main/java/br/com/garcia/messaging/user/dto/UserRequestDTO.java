package br.com.garcia.messaging.user.dto;

import br.com.garcia.messaging.user.model.UserModel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UserRequestDTO(
    @NotBlank String name, 
    @NotBlank @Email String email
) {
    public UserModel toEntity() {
        UserModel userModel = new UserModel();
        userModel.setName(this.name);
        userModel.setEmail(this.email);
        return userModel;
    }
}
