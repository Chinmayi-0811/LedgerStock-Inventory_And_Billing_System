# LedgerStock — Inventory & Billing System

A full-stack Inventory and Billing System built with **Java 17**, **Spring Boot 3.3**, **Spring Data JPA (Hibernate)**, **Spring Security 6 (JWT)**, **OpenPDF**, **React (Vite + React Router + Axios)**, **MySQL / H2**, and **Docker Compose**.

## Project Structure

- `backend/` — Spring Boot 3.3 Maven project (`com.chinmayi.inventory`)
  - `controller/` — REST controllers (`AuthController`, `ProductController`, `InvoiceController`, `ReportController`)
  - `service/` — Business logic, `@Transactional` billing with `PESSIMISTIC_WRITE` sorted locking, OpenPDF generation, sales reports
  - `repository/` — Spring Data JPA repositories
  - `model/` — JPA entities (`Product`, `Invoice`, `InvoiceItem`, `User`, `Role`)
  - `dto/` — Java `record` DTOs with Jakarta Bean Validation
  - `exception/` — Custom exceptions + `@RestControllerAdvice` JSON error handler
  - `security/` — Stateless JWT filter (`jjwt`), `BCryptPasswordEncoder`, 401/403 JSON handlers, `SecurityConfig`
  - `config/` — First-startup ADMIN bootstrap from environment variables and shop metadata
- `frontend/` — Standalone React + Vite + TypeScript + React Router + Axios SPA

## Running Locally (H2 In-Memory Default)

1. Copy `.env.example` to `.env` and fill in `JWT_SECRET`, `ADMIN_USERNAME`, and `ADMIN_PASSWORD`.
2. Start the Spring Boot backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Start the React frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
4. Open `http://localhost:5173` and sign in with your configured admin account (or use the First Admin Setup tab if `ADMIN_USERNAME`/`ADMIN_PASSWORD` were left blank).

## Running with Docker Compose (MySQL + Spring Boot + Nginx)

1. Copy `.env.example` to `.env` and set `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `ADMIN_USERNAME`, and `ADMIN_PASSWORD`.
2. Launch all services:
   ```bash
   docker compose up --build
   ```
3. Open `http://localhost:5173`.

## Running Backend Unit Tests

```bash
cd backend
mvn test
```
