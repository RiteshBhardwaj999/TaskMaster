# TaskMaster - Task Tracking & Management API

[![CI](https://github.com/RiteshBhardwaj999/TaskMaster/actions/workflows/ci.yml/badge.svg)](https://github.com/RiteshBhardwaj999/TaskMaster/actions/workflows/ci.yml)

A backend REST API for task tracking and team collaboration, built with **Java 21** and **Spring Boot 4.1.0**.

## Features

- **User Authentication** — Registration, login, JWT-based session management, secure logout
- **Task Management** — Full CRUD with filtering, sorting, searching, and pagination
- **Team Collaboration** — Create teams, invite members, role-based access (Owner/Admin/Member)
- **Comments & Attachments** — Discuss tasks and attach files
- **Real-Time Notifications** — WebSocket (STOMP) push notifications for task assignments and updates

## Tech Stack

| Component        | Technology                        |
|-----------------|-----------------------------------|
| Framework       | Spring Boot 4.1.0                 |
| Language        | Java 21                           |
| Database        | PostgreSQL                        |
| ORM             | Spring Data JPA / Hibernate       |
| Authentication  | Spring Security + JWT (jjwt)      |
| Real-Time       | WebSocket + STOMP + SockJS        |
| Validation      | Jakarta Bean Validation           |
| API Docs        | springdoc-openapi (Swagger UI)     |
| Testing         | JUnit 5, Mockito, H2 (in-memory)   |
| CI              | GitHub Actions                    |
| Build Tool      | Maven                             |

## Project Structure

```
src/main/java/com/example/taskmaster/
├── config/           # WebSocket + OpenAPI/Swagger configuration
├── controller/       # REST API endpoints
├── dto/              # Data Transfer Objects (request/response)
├── entity/           # JPA entities (database models)
├── enums/            # Enum types (TaskStatus, TaskPriority, TeamRole)
├── exception/        # Custom exceptions + global handler
├── mapper/           # Entity ↔ DTO conversion
├── repository/       # Spring Data JPA repositories
├── security/         # JWT filter, provider, Spring Security config
└── service/          # Business logic
```

## Prerequisites

- **Java 21** or higher
- **Maven 3.8+**
- **PostgreSQL 14+**

## Setup & Run

### 1. Database Setup

Create a PostgreSQL database:

```sql
CREATE DATABASE taskmaster_db;
```

### 2. Configure Database Connection

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/taskmaster_db
spring.datasource.username=postgres
spring.datasource.password=your_password
```

### 3. Build & Run

```bash
# Build the project
./mvnw clean install -DskipTests

# Run the application
./mvnw spring-boot:run
```

The API starts at `http://localhost:8080`.

### 4. Explore the API with Swagger UI

Once the app is running, open **http://localhost:8080/swagger-ui/index.html** in a browser.
Every endpoint below is documented there and can be called directly from the page —
click **Authorize**, paste a JWT (obtained from `/api/auth/login`), and try any protected
endpoint without needing Postman or curl. The raw OpenAPI spec is served at
`http://localhost:8080/v3/api-docs`.

## Running the Tests

```bash
./mvnw clean test
```

The full suite (unit tests for `AuthService`/`TaskService` plus an end-to-end
`AuthIntegrationTest` that exercises the real HTTP → Security → Service → JPA stack)
runs against an **in-memory H2 database** — no PostgreSQL instance, Docker, or network
access is required. This is also what runs in CI (see the badge above) on every push
and pull request against `master`.

## API Endpoints

### Authentication
| Method | Endpoint              | Description          | Auth Required |
|--------|-----------------------|----------------------|---------------|
| POST   | `/api/auth/register`  | Register new user    | No            |
| POST   | `/api/auth/login`     | Login                | No            |
| GET    | `/api/auth/profile`   | Get my profile       | Yes           |
| PUT    | `/api/auth/profile`   | Update my profile    | Yes           |
| POST   | `/api/auth/logout`    | Logout (blacklist token) | Yes       |

### Tasks
| Method | Endpoint                    | Description                        | Auth Required |
|--------|-----------------------------|------------------------------------|---------------|
| POST   | `/api/tasks`                | Create a task                      | Yes           |
| GET    | `/api/tasks/{id}`           | Get a task by ID                   | Yes           |
| GET    | `/api/tasks/my`             | Get my assigned tasks              | Yes           |
| GET    | `/api/tasks/team/{teamId}`  | Get tasks by team                  | Yes           |
| GET    | `/api/tasks/search`         | Search tasks by keyword            | Yes           |
| PUT    | `/api/tasks/{id}`           | Update a task                      | Yes           |
| DELETE | `/api/tasks/{id}`           | Delete a task                      | Yes           |

**Query Parameters for filtering/sorting:**
- `status` — Filter by status: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`
- `page` — Page number (0-based)
- `size` — Items per page (default: 10)
- `sort` — Sort field and direction: `dueDate,asc` or `createdAt,desc`

### Teams
| Method | Endpoint                                | Description         | Auth Required |
|--------|-----------------------------------------|---------------------|---------------|
| POST   | `/api/teams`                            | Create a team       | Yes           |
| GET    | `/api/teams/{id}`                       | Get team details    | Yes           |
| GET    | `/api/teams/my`                         | Get my teams        | Yes           |
| POST   | `/api/teams/{id}/members`               | Add member by email | Yes           |
| DELETE | `/api/teams/{id}/members/{userId}`      | Remove member       | Yes           |
| DELETE | `/api/teams/{id}`                       | Delete team         | Yes           |

### Comments
| Method | Endpoint                                  | Description       | Auth Required |
|--------|-------------------------------------------|-------------------|---------------|
| POST   | `/api/tasks/{taskId}/comments`            | Add comment       | Yes           |
| GET    | `/api/tasks/{taskId}/comments`            | Get comments      | Yes           |
| DELETE | `/api/tasks/{taskId}/comments/{commentId}`| Delete comment    | Yes           |

### Attachments
| Method | Endpoint                                              | Description       | Auth Required |
|--------|-------------------------------------------------------|-------------------|---------------|
| POST   | `/api/tasks/{taskId}/attachments`                     | Upload file       | Yes           |
| GET    | `/api/tasks/{taskId}/attachments`                     | List attachments  | Yes           |
| GET    | `/api/tasks/{taskId}/attachments/{id}/download`       | Download file     | Yes           |
| DELETE | `/api/tasks/{taskId}/attachments/{id}`                | Delete attachment | | Yes           |

### WebSocket
Connect to `ws://localhost:8080/ws` using STOMP protocol.

**Subscribe to notifications:**
- `/topic/user/{userId}/notifications` — Personal notifications (task assignments)
- `/topic/team/{teamId}/notifications` — Team notifications (task updates, comments)

## Example API Usage

### Register a User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "John Doe",
    "email": "john@example.com",
    "password": "password123"
  }'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "password": "password123"
  }'
```

### Create a Team (use token from login response)
```bash
curl -X POST http://localhost:8080/api/teams \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Development Team",
    "description": "Backend development team"
  }'
```

### Create a Task
```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Fix login bug",
    "description": "Users cannot login with special characters in password",
    "dueDate": "2026-08-01",
    "priority": "HIGH",
    "teamId": 1,
    "assigneeId": 1
  }'
```

### Filter Tasks by Status
```bash
curl "http://localhost:8080/api/tasks/my?status=OPEN&page=0&size=10&sort=dueDate,asc" \
  -H "Authorization: Bearer <your-jwt-token>"
```

## Architecture

```
Client → Controller → Service → Repository → Database
                ↓
           EntityMapper (Entity ↔ DTO conversion)
                ↓
         NotificationService → WebSocket → Client
```

- **Controller Layer** — Handles HTTP requests, input validation, delegates to services
- **Service Layer** — Business logic, authorization checks, transaction management
- **Repository Layer** — Database access via Spring Data JPA (auto-generated queries)
- **Security Layer** — JWT authentication filter intercepts every request
- **Notification Layer** — Pushes real-time updates via WebSocket/STOMP

## Security Model

- Passwords hashed with **BCrypt** (salted, deliberately slow)
- **JWT tokens** for stateless authentication (24-hour expiry)
- Token blacklisting for secure logout
- Team-based authorization — users can only access tasks within their teams
- Role-based permissions within teams (Owner > Admin > Member)
