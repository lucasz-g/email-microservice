# Email Microservices com RabbitMQ

Projeto de estudo sobre comunicação assíncrona entre microsserviços usando Java, Spring Boot, RabbitMQ e PostgreSQL.

O repositório contém duas aplicações Spring independentes:

- `user`: cadastra usuários e publica eventos de e-mail;
- `email`: consome as mensagens da fila de e-mail;
- RabbitMQ: desacopla o produtor do consumidor;
- PostgreSQL: mantém um banco separado para cada microsserviço.

> Status atual: o fluxo `user → RabbitMQ → email` está funcionando. O consumidor ainda recebe e exibe a mensagem como `String`. Conversão JSON, persistência do e-mail e envio via SMTP são próximos passos.

## Arquitetura

```mermaid
flowchart LR
    Client[Cliente] -->|HTTP| User[Microsserviço user]
    User --> UserDB[(PostgreSQL user)]
    User -->|publica mensagem| Queue[[RabbitMQ<br/>email-queue]]
    Queue -->|entrega mensagem| Email[Microsserviço email]
    Email --> EmailDB[(PostgreSQL email)]
    Email -. próximo passo .-> SMTP[Servidor SMTP]
    SMTP -. entrega .-> Recipient[Usuário final]
```

O microsserviço `user` não chama uma API HTTP do `email`. Ele publica uma mensagem no RabbitMQ e pode concluir sua própria requisição sem aguardar o processamento do e-mail.

## Estrutura do monorepo

```text
email-microservice/
├── user/                    # Produtor e API de usuários
├── email/                   # Consumidor da fila
├── RABBITMQ-NOTION.md       # Documentação didática detalhada
└── README.md
```

Os dois projetos estarem no mesmo repositório caracteriza um monorepo. Isso não transforma as aplicações em um monolito: cada serviço possui seu próprio `pom.xml`, processo, porta e banco de dados.

## Tecnologias

- Java 21
- Spring Boot 4.1
- Spring Web MVC
- Spring Data JPA
- Spring AMQP
- RabbitMQ
- PostgreSQL
- Docker Compose
- Maven Wrapper

## Responsabilidades

### Microsserviço `user`

- expõe a API de usuários na porta `8081`;
- persiste usuários no banco `ms-user-ms`;
- cria um `EmailEvent` após o cadastro;
- publica a mensagem em `email-queue` usando `RabbitTemplate`.

### Microsserviço `email`

- executa na porta `8080`;
- declara a fila durável `email-queue`;
- mantém um consumidor com `@RabbitListener`;
- atualmente recebe e exibe a mensagem no console;
- futuramente persistirá o processamento e enviará o e-mail via SMTP.

### RabbitMQ

- recebe mensagens do produtor;
- mantém as mensagens na fila;
- entrega as mensagens ao consumidor disponível;
- pode ser administrado pelo painel em `http://localhost:15672`.

## Pré-requisitos

- Java 21
- Docker Desktop
- PowerShell

Não é necessário instalar Maven globalmente, pois cada projeto possui Maven Wrapper.

## Executando localmente

Atualmente, apenas os bancos e o RabbitMQ são executados em containers. As aplicações Spring são executadas no Windows pela IDE ou pelo Maven Wrapper.

### 1. Iniciar a infraestrutura do `email`

Na raiz do repositório:

```powershell
docker compose -f .\email\docker-compose.yml up -d
```

Esse comando inicia:

- PostgreSQL do `email` em `localhost:5433`;
- RabbitMQ em `localhost:5672`;
- painel do RabbitMQ em `localhost:15672`.

Credenciais locais do painel:

```text
usuário: guest
senha: guest
```

### 2. Iniciar o PostgreSQL do `user`

```powershell
docker compose -f .\user\docker-compose.yml up -d
```

O banco do `user` fica disponível em `localhost:5435`.

### 3. Verificar os containers

```powershell
docker compose -f .\email\docker-compose.yml ps
docker compose -f .\user\docker-compose.yml ps
```

### 4. Iniciar o consumidor

Em um terminal:

```powershell
cd email
.\mvnw.cmd spring-boot:run
```

### 5. Iniciar o produtor

Em outro terminal, partindo novamente da raiz:

```powershell
cd user
.\mvnw.cmd spring-boot:run
```

## API do `user`

Base URL:

```text
http://localhost:8081/users
```

### Cadastrar usuário

```http
POST /users/create-user
Content-Type: application/json
```

Payload:

```json
{
  "name": "Maria",
  "email": "maria@example.com"
}
```

Ao cadastrar o usuário, o serviço:

1. valida os dados recebidos;
2. persiste o usuário;
3. cria um `EmailEvent` de boas-vindas;
4. publica a mensagem em `email-queue`;
5. retorna os dados do usuário criado.

### Listar usuários

```http
GET /users
```

Exemplo de resposta:

```json
[
  {
    "userId": "a52a2923-ec3d-4adf-994b-7001988974ac",
    "name": "Maria",
    "email": "maria@example.com"
  }
]
```

## Contrato planejado do evento

```json
{
  "userId": "a52a2923-ec3d-4adf-994b-7001988974ac",
  "mailTo": "maria@example.com",
  "subject": "Boas vindas",
  "body": "Olá, Maria! Seja bem-vinda ao nosso serviço"
}
```

O contrato já é representado por `EmailEvent` no produtor. Entretanto, a versão atual ainda publica `emailEvent.toString()` e o consumidor recebe uma `String`. A próxima evolução será configurar `JacksonJsonMessageConverter` nos dois serviços e consumir um objeto estruturado.

## Parando o ambiente

```powershell
docker compose -f .\email\docker-compose.yml down
docker compose -f .\user\docker-compose.yml down
```

Esses comandos removem os containers e preservam os volumes. Evite `down -v` se não quiser apagar os dados dos bancos e do RabbitMQ.

## Docker Compose na raiz

Um único `docker-compose.yml` na raiz pode centralizar toda a execução.

Há duas etapas possíveis:

1. **Infraestrutura centralizada:** subir os dois PostgreSQL e o RabbitMQ, enquanto as aplicações continuam sendo executadas pela IDE.
2. **Ambiente completo:** subir PostgreSQL, RabbitMQ, `user` e `email` como containers.

Para a segunda etapa, cada microsserviço precisará de um `Dockerfile`. Dentro da rede Docker, as aplicações usarão os nomes dos serviços em vez de `localhost`, por exemplo:

```text
jdbc:postgresql://postgres-user:5432/ms-user-ms
rabbitmq:5672
```

O Compose raiz ainda não foi criado porque os microsserviços ainda são executados fora do Docker.

## Próximos passos

### Necessário agora

- substituir o envio com `toString()` por JSON;
- fazer o consumidor receber um `EmailEvent`;
- remover tratamentos genéricos de exceção conforme o fluxo amadurecer.

### Bom próximo passo

- persistir o processamento no banco do `email`;
- integrar um servidor SMTP;
- registrar os estados `PENDING`, `SENT` e `ERROR`;
- externalizar credenciais com variáveis de ambiente.

### Melhoria futura

- criar exchange e routing key;
- configurar retry e Dead Letter Queue;
- adicionar testes de integração;
- criar `Dockerfile` para cada microsserviço;
- criar um Compose único na raiz.

## Documentação complementar

Consulte [RABBITMQ-NOTION.md](./RABBITMQ-NOTION.md) para uma explicação detalhada sobre produtor, consumidor, fila, configurações YAML e evolução para mensagens JSON.
