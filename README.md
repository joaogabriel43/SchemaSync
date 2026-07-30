# SchemaSync 🚀

SchemaSync is a full-stack, enterprise-grade SQL migration risk analysis engine. It evaluates SQL scripts to detect operations that might cause database locks or downtime (e.g., `ALTER TABLE`, dropping columns without backward compatibility) before they reach production.

## 🌟 Key Features
- **Heuristic Risk Engine**: Detects `BREAKING`, `WARNING`, and `INFO` level violations in `.sql` files using AST parsing.
- **CI/CD Integration**: Includes a custom GitHub Action (`schemasync-action`) to block PRs if breaking SQL changes are detected.
- **Robust Architecture**: Built with Java 21 and Spring Boot 3.2 following strict Clean Architecture principles.
- **Modern Dashboard**: Angular 17 SPA with Standalone Components and Angular Material for visualizing migration history and diffs.
- **Stateless Security**: Secure JWT authentication using Bcrypt hashing and SessionStorage mitigation against persistent XSS.

## 🏗️ Architecture & Tech Stack

### Backend
- **Language/Framework**: Java 21, Spring Boot 3.2
- **Architecture**: Clean Architecture (Domain -> Application -> Infrastructure -> Presentation)
- **Database**: PostgreSQL (Migrations via Flyway)
- **Security**: Spring Security, JWT (Stateless)
- **Testing**: Testcontainers (Integration), Jqwik (Property-based), JaCoCo (Coverage)
- **Core Library**: JSQLParser (Abstract Syntax Tree analysis)

### Frontend
- **Framework**: Angular 17 (Standalone Components, No NgModules, No SSR)
- **UI Toolkit**: Angular Material
- **Features**: Split-view CSS Grid Diff, HttpInterceptors (Loading/Errors), Route Guards.

### DevOps
- **Orchestration**: Docker Compose (Multi-stage builds)
- **CI/CD**: Custom Composite GitHub Action

## 🚀 Quick Start (1-Click Deployment)

The entire ecosystem (PostgreSQL, Backend API, and Angular Frontend) can be started locally using Docker.

1. Clone the repository.
2. Ensure Docker and Docker Compose are installed.
3. Run the following command from the root directory:
```bash
docker-compose up --build
```

**Services Available:**
- **Frontend Dashboard**: `http://localhost:80`
- **Backend API**: `http://localhost:8080`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **Database**: `localhost:5432`

## 📚 API Documentation
The API is documented via OpenAPI/Swagger. Once the backend is running, access `http://localhost:8080/swagger-ui.html`. 
You can use the **Authorize** button to inject your JWT Bearer token and test secured endpoints directly from the UI.

## 🛠️ Local Development
If you prefer running the applications outside of Docker:
- **Backend**: `mvn clean spring-boot:run`
- **Frontend**: `cd schemasync-frontend && npm install && npm run dev`

## 🛡️ License
This project is for portfolio and demonstration purposes.
