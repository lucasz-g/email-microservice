package br.com.garcia.messaging.user.producer;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EmailProducer {

    private final RabbitTemplate rabbitTemplate;
    private final String QUEUE_NAME = "email-queue";

    public EmailProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    
    // Teste de mensagem dinâmica
    public void sendMessageToQueue(String message) {
        try {
            rabbitTemplate.convertAndSend(QUEUE_NAME, message);
        } catch (AmqpException exception) {
            System.out.println("Erro em" + exception);
        }
    }
    
    // Implementar depois
    public void sendEmailToQueue(EmailEvent emailModel) {
        System.out.println("Enviando");
        try {
            rabbitTemplate.convertAndSend(QUEUE_NAME, emailModel.toString());
        } catch (AmqpException exception) {
            System.out.println("Erro em" + exception);
        }
    }

}
