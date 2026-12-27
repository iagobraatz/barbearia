# Barbearia: sistema de agendamento

![CI](https://github.com/iagobraatz/barbearia/actions/workflows/ci.yml/badge.svg)

Aplicação web para a equipe de uma barbearia organizar clientes, barbeiros, serviços e horários. Projeto de estudo e portfólio, feito para rodar localmente.

## Telas

### Agenda do dia
![Agenda do dia com horários agendados e concluídos](docs/agenda.png)

### Horários livres
![Lista de horários livres do barbeiro escolhido](docs/horarios.png)

### Usuários e perfis
![Tela de usuários com administrador e atendente](docs/usuarios.png)

## Funcionalidades
- Usuários no banco, senhas com BCrypt e token JWT válido por 8 horas
- Cada usuário pode trocar a própria senha
- Perfis: o administrador gerencia usuários, barbeiros e serviços; o atendente cuida da agenda e dos clientes
- Cadastro, edição e exclusão de clientes, barbeiros e serviços
- Agenda por dia, com conclusão e cancelamento de horários
- Horário final calculado pela duração do serviço
- Preço registrado no momento do agendamento, preservando o histórico
- Lista de horários livres por barbeiro e serviço
- Reagendamento sem precisar cancelar
- Expediente de segunda a sábado, das 9h às 19h
- Resumo de atendimentos e faturamento do dia
- Confirmação de horário pelo WhatsApp

## Destaques técnicos
- O próprio PostgreSQL impede horários sobrepostos para o mesmo barbeiro (`exclude using gist`), mesmo com requisições simultâneas. Horários cancelados liberam a vaga.
- Banco versionado com Flyway
- API sem sessão, protegida com Spring Security

## Tecnologias
Java 21, Spring Boot 4.2, Spring Data JPA, PostgreSQL, React 19, React Router e Vite.

## Como rodar
Pré-requisitos: JDK 21, Node.js 26 e PostgreSQL.

1. Crie um banco chamado `barbearia`. O usuário esperado é `postgres`.
2. Copie `backend/application-local.properties.example` para `backend/src/main/resources/application-local.properties` e preencha a senha do banco, o login e a senha do primeiro administrador e o segredo do JWT (32 caracteres ou mais).
3. Inicie o backend (porta 8080):
   ```
   cd backend
   .\mvnw spring-boot:run      # Linux/macOS: ./mvnw spring-boot:run
   ```
4. Em outro terminal, inicie o frontend:
   ```
   cd frontend
   npm install
   npm run dev
   ```
5. Acesse http://localhost:5173

## Testes
Crie o banco `barbearia_teste` (os dados dele são apagados a cada teste) e rode, na pasta `backend`:
```
.\mvnw test
```
Cobrem login, horários sobrepostos, expediente, reagendamento, horários livres, cancelamento, permissões, preço histórico e pedidos simultâneos. O GitHub Actions roda os testes, o lint e o build a cada push.

## API
Todas as rotas, exceto o login, exigem `Authorization: Bearer <token>`.

| Método | Rota | Função |
|---|---|---|
| POST | `/api/login` | Entrar |
| GET, POST | `/api/clientes`, `/api/barbeiros`, `/api/servicos` | Listar e criar |
| PUT, DELETE | `/api/{recurso}/{id}` | Editar e excluir |
| GET, POST | `/api/usuarios` | Listar e criar usuários (somente administrador) |
| DELETE | `/api/usuarios/{id}` | Excluir usuário (somente administrador) |
| PUT | `/api/minha-senha` | Trocar a própria senha |
| GET | `/api/agendamentos?dia=AAAA-MM-DD` | Agenda do dia |
| POST | `/api/agendamentos` | Agendar |
| PUT | `/api/agendamentos/{id}` | Reagendar |
| GET | `/api/agendamentos/horarios?dia=&barbeiroId=&servicoId=` | Horários livres |
| PATCH | `/api/agendamentos/{id}/CONCLUIDO` ou `/CANCELADO` | Mudar status |

## Estrutura
- `backend/`: API em Spring Boot (migrações em `src/main/resources/db/migration`)
- `frontend/`: interface em React

## Próximos passos
- Docker Compose para o banco
- Página para o cliente marcar o próprio horário

## Licença
Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).

## Autor
**Iago Kainan Bubolz Braatz**, [github.com/iagobraatz](https://github.com/iagobraatz)
