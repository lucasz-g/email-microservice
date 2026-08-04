package br.com.garcia.messaging.user;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import br.com.garcia.messaging.user.producer.EmailProducer;

@SpringBootApplication
public class UserApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserApplication.class, args);
	}

	@Bean
	CommandLineRunner testarRabbit(EmailProducer emailProducer) {
		
		return args -> {
			emailProducer.sendMessageToQueue("Serviço de usuário inicializado");
		};
	}

}
