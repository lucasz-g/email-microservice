# Primeiro fluxo RabbitMQ com Spring Boot

## Objetivo

Este projeto possui dois microsserviços:

- `user`: produtor da mensagem;
- `email`: consumidor da mensagem;
- RabbitMQ: intermediário que recebe, armazena e entrega a mensagem.

Fluxo esperado:

```text
Requisição para o user
        ↓
User cria um EmailEvent
        ↓
RabbitTemplate publica em email-queue
        ↓
RabbitMQ mantém a mensagem na fila
        ↓
@RabbitListener do email consome a mensagem
        ↓
Email processa e persiste o resultado
```

O produtor e o consumidor não se chamam diretamente. Os dois se conectam ao mesmo RabbitMQ.

---

## Responsabilidade de cada configuração

### `docker-compose.yml`

O Compose cria a infraestrutura local:

- PostgreSQL;
- RabbitMQ;
- portas;
- usuários e senhas da infraestrutura;
- volumes para preservar dados.

### `application.yml`

O `application.yml` ensina a aplicação Spring a encontrar a infraestrutura:

- endereço e credenciais do banco;
- endereço e credenciais do RabbitMQ;
- porta HTTP do microsserviço;
- propriedades próprias da aplicação, como o nome da fila.

Resumo:

```text
Docker Compose cria o recurso.
application.yml conecta a aplicação ao recurso.
```

---

## Infraestrutura local atual

Neste primeiro momento, os dois microsserviços são executados pela IDE ou pelo Maven, enquanto PostgreSQL e RabbitMQ são executados no Docker.

Por isso, as aplicações usam `localhost`:

```text
user executando no Windows  ─┐
                             ├─ localhost:5672 → RabbitMQ no Docker
email executando no Windows ─┘
```

O projeto deve ter apenas um RabbitMQ local. Não é necessário criar um RabbitMQ para cada microsserviço.

---

## Microsserviço `user` — produtor

### `user/docker-compose.yml`

O Compose do `user` cria somente seu próprio PostgreSQL:

```yaml
services:
  postgres:
    image: postgres:16-alpine
    container_name: postgres-user-db
    environment:
      POSTGRES_DB: ms-user-ms
      POSTGRES_USER: postgres-user
      POSTGRES_PASSWORD: postgres-password
    ports:
      - "5435:5432"
    volumes:
      - postgres-user-data:/var/lib/postgresql/data

volumes:
  postgres-user-data:
```

Não se adiciona outro RabbitMQ aqui porque o produtor usará o broker compartilhado iniciado pelo Compose do `email`.

### `user/application.yml`

```yaml
spring:
  application:
    name: user

  datasource:
    url: jdbc:postgresql://localhost:5435/ms-user-ms
    username: postgres-user
    password: postgres-password
    driver-class-name: org.postgresql.Driver

  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect

  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest

server:
  port: 8081

app:
  rabbitmq:
    queue:
      email: email-queue
```

O bloco `spring.rabbitmq` configura a conexão. O bloco `app.rabbitmq.queue.email` é uma propriedade criada pelo projeto para centralizar o nome do destino.

### Dependência Maven

O produtor precisa do starter AMQP:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

Com essa dependência e o `application.yml`, o Spring Boot cria automaticamente o `RabbitTemplate`.

### O que é o `RabbitTemplate`?

É a classe do Spring usada para publicar mensagens no RabbitMQ. Ela tem um papel parecido com:

- `JdbcTemplate` para SQL;
- um client HTTP para APIs;
- `RabbitTemplate` para RabbitMQ.

### Primeira versão do produtor: mensagem `String`

Esta é a versão mais simples para aprender o fluxo:

```java
package br.com.garcia.messaging.user.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EmailProducer {

    private final RabbitTemplate rabbitTemplate;
    private final String emailQueue;

    public EmailProducer(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.queue.email}") String emailQueue) {
        this.rabbitTemplate = rabbitTemplate;
        this.emailQueue = emailQueue;
    }

    public void sendEmailToQueue(String mensagem) {
        rabbitTemplate.convertAndSend(emailQueue, mensagem);
    }
}
```

Explicação:

- `@Component`: registra o produtor como objeto gerenciado pelo Spring;
- injeção pelo construtor: recebe o `RabbitTemplate` autoconfigurado;
- `@Value`: lê `email-queue` do `application.yml`;
- `convertAndSend`: converte e publica a mensagem;
- primeiro argumento: nome da fila de destino;
- segundo argumento: conteúdo da mensagem.

Não se deve receber `ObjectMapper` como payload. `ObjectMapper` é uma ferramenta de conversão JSON, não representa os dados do e-mail.

---

## Microsserviço `email` — consumidor

### `email/docker-compose.yml`

Esse Compose cria o PostgreSQL do `email` e o RabbitMQ compartilhado:

```yaml
services:
  postgres:
    image: postgres:16-alpine
    container_name: postgres-email-db
    environment:
      POSTGRES_DB: ms-email-ms
      POSTGRES_USER: postgres-email
      POSTGRES_PASSWORD: postgres-password
    ports:
      - "5433:5432"
    volumes:
      - postgres-email-data:/var/lib/postgresql/data

  rabbitmq:
    image: rabbitmq:3-management
    container_name: rabbitmq-email
    ports:
      - "5672:5672"
      - "15672:15672"
    volumes:
      - rabbitmq-email-data:/var/lib/rabbitmq

volumes:
  postgres-email-data:
  rabbitmq-email-data:
```

Portas do RabbitMQ:

- `5672`: protocolo AMQP usado pelas aplicações;
- `15672`: painel web disponível em `http://localhost:15672`;
- `guest/guest`: credenciais locais padrão.

O volume `rabbitmq-email-data` preserva os dados do broker quando o container é recriado.

### `email/application.yml`

```yaml
spring:
  application:
    name: email

  datasource:
    url: jdbc:postgresql://localhost:5433/ms-email-ms
    username: postgres-email
    password: postgres-password
    driver-class-name: org.postgresql.Driver

  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect

  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest

server:
  port: 8080

app:
  rabbitmq:
    queue:
      email: email-queue
```

Mesmo que o consumidor já tenha o nome da fila no Java, também é útil centralizá-lo no YAML para evitar texto duplicado.

### Declaração da fila

```java
package br.com.garcia.messaging.email.config;

import org.springframework.amqp.core.Queue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public Queue emailQueue(
            @Value("${app.rabbitmq.queue.email}") String queueName) {
        return new Queue(queueName, true);
    }
}
```

Explicação:

- `@Configuration`: classe de configuração do Spring;
- `@Bean`: objeto criado e gerenciado pelo Spring;
- `Queue`: representa a fila que será declarada no RabbitMQ;
- `true`: fila durável, capaz de sobreviver ao reinício do broker;
- quando o `email` inicia, o Spring verifica e declara `email-queue`.

Durabilidade da fila e persistência da mensagem são conceitos diferentes. O `true` deixa a fila durável, mas a mensagem também precisa ser publicada como persistente para sobreviver a uma falha do broker.

### Primeira versão do consumidor: mensagem `String`

```java
package br.com.garcia.messaging.email.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailConsumer {

    @RabbitListener(queues = "${app.rabbitmq.queue.email}")
    public void listenEmailQueue(String mensagem) {
        System.out.println("Mensagem recebida: " + mensagem);
    }
}
```

Explicação:

- `@RabbitListener`: cria um consumidor que fica aguardando mensagens;
- `queues`: informa qual fila deve ser observada;
- quando chega uma mensagem, o Spring chama o método;
- se o método terminar normalmente, a mensagem é confirmada e removida da fila;
- se o processamento falhar, o comportamento dependerá das configurações de confirmação, reentrega e retry.

---

## Segunda etapa: mensagem estruturada em JSON

Depois de validar o fluxo com `String`, o próximo passo é representar a mensagem com um contrato.

Exemplo:

```java
public record EmailEvent(
        UUID userId,
        String emailTo,
        String subject,
        String body) {
}
```

Um evento é diferente de uma entidade JPA:

- entidade representa dados persistidos e regras internas do serviço;
- evento representa o contrato de comunicação entre serviços;
- não é recomendado publicar diretamente `EmailModel` na fila.

O produtor e o consumidor precisam conhecer o mesmo formato JSON e os mesmos campos. Cada microsserviço pode ter sua própria classe `EmailEvent`, desde que o contrato permaneça compatível.

### Conversor JSON no Spring AMQP 4

No Spring AMQP 4, usado pelo projeto, o conversor Jackson 3 é `JacksonJsonMessageConverter`:

```java
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMessageConfig {

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
```

Esse Bean deve existir nos dois microsserviços:

- no `user`, converte `EmailEvent` Java para JSON;
- no `email`, converte o JSON recebido para o `EmailEvent` local.

Quando há um Bean `MessageConverter`, o Spring Boot o associa ao `RabbitTemplate` e à infraestrutura padrão do `@RabbitListener`.

O produtor passa a receber o evento:

```java
public void sendEmailToQueue(EmailEvent evento) {
    rabbitTemplate.convertAndSend(emailQueue, evento);
}
```

E o consumidor passa a receber o mesmo contrato:

```java
@RabbitListener(queues = "${app.rabbitmq.queue.email}")
public void listenEmailQueue(EmailEvent evento) {
    System.out.println("E-mail recebido para: " + evento.emailTo());
}
```

---

## Ordem para executar localmente

Na raiz do projeto:

```powershell
docker compose -f .\email\docker-compose.yml up -d
docker compose -f .\user\docker-compose.yml up -d
```

Validar:

```powershell
docker compose -f .\email\docker-compose.yml ps
docker compose -f .\user\docker-compose.yml ps
```

Depois, iniciar primeiro o consumidor:

```powershell
cd email
.\mvnw.cmd spring-boot:run
```

Em outro terminal, iniciar o produtor:

```powershell
cd user
.\mvnw.cmd spring-boot:run
```

Iniciar o consumidor primeiro não é uma obrigação técnica, pois a fila pode armazenar mensagens. Para o primeiro teste, porém, essa ordem facilita acompanhar os logs e identificar erros.

Para parar sem apagar os volumes:

```powershell
docker compose -f .\email\docker-compose.yml down
docker compose -f .\user\docker-compose.yml down
```

Evitar `down -v` quando não quiser apagar os dados persistidos.

---

## Quando os microsserviços também estiverem no Docker

As configurações atuais usam `localhost` porque o Java roda no Windows. Se `user` e `email` forem transformados em containers, `localhost` passará a representar o próprio container.

Nesse cenário, os serviços devem estar na mesma rede Docker e usar os nomes dos serviços:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/nome-do-banco
  rabbitmq:
    host: rabbitmq
    port: 5672
```

Essa mudança não é necessária na etapa atual.

---

## Necessário agora

1. Manter um único RabbitMQ local.
2. Conectar `user` e `email` em `localhost:5672`.
3. Centralizar `email-queue` nos dois `application.yml`.
4. Corrigir o produtor para enviar uma `String`, não um `ObjectMapper`.
5. Testar o fluxo `user → RabbitMQ → email`.

## Bom próximo passo

1. Criar `EmailEvent`.
2. Configurar `JacksonJsonMessageConverter` nos dois serviços.
3. Publicar e consumir JSON.
4. Validar os campos recebidos antes de enviar o e-mail.

## Melhoria futura

1. Retirar senhas dos arquivos YAML e usar variáveis de ambiente.
2. Criar exchange e routing key quando houver mais tipos de evento.
3. Configurar retry e Dead Letter Queue (DLQ).
4. Adicionar testes de integração com RabbitMQ.
5. Centralizar a infraestrutura compartilhada em um Compose na raiz do projeto.

---

## Modelo mental final

```text
Docker Compose
    cria RabbitMQ e bancos

application.yml
    informa onde cada aplicação encontra RabbitMQ e banco

RabbitConfig do email
    declara email-queue

RabbitTemplate do user
    publica uma mensagem em email-queue

@RabbitListener do email
    aguarda e processa mensagens de email-queue
```
