# BLMIS IAM POC - Simplified Microservices Architecture

This is a Proof of Concept (POC) implementation for the Bhutan Labour Management Information System (BLMIS) Identity and Access Management (IAM) system using a simplified Spring Cloud microservices architecture.

## Architecture Overview

The system consists of:

1. **API Gateway** - Spring Cloud Gateway with:
   - JWT Token Validation
   - Rate Limiting (per user/role/endpoint)
   - Circuit Breaker (Resilience4j)
   - Request/Response Logging
   - API Versioning (`/v1/`, `/v2/`)
   - Routing to downstream services

2. **Auth Service** - Authentication and authorization service providing:
   - NDI OAuth 2.0/OIDC Integration
   - Login via NDI
   - Signup via NDI (first-time user registration)
   - Token Refresh
   - Password Management (forgot/reset)

3. **IAM Service** - Admin operations service providing:
   - User Management (Keycloak integration)
   - Group Management (Keycloak integration)
   - Role Management (Keycloak integration)
   - Program/Report Assignment (via Keycloak user attributes)

4. **Keycloak** - Centralized Identity and Access Management:
   - Session Management
   - MFA Support
   - SSO Support
   - User Storage

## Technology Stack

- **Java 21** - Programming language
- **Spring Boot 3.2.3** - Application framework
- **Spring Cloud Gateway** - API Gateway with JWT validation, rate limiting, circuit breaker
- **Spring Security OAuth 2.0 Client** - NDI OAuth integration
- **Resilience4j** - Circuit breaker and resilience patterns
- **Keycloak 26.0.1** - Identity and Access Management
- **PostgreSQL 16** - Database for Keycloak
- **Valkey 7.2** - Redis-compatible caching layer (for rate limiting and caching)
- **Docker & Kubernetes** - Containerization and orchestration

## Audit & Logging Strategy

- **Keycloak Audit Logs**: All IAM-related operations (user, group, role, program/report assignment changes) are automatically logged by Keycloak
- **Distributed Tracing**: Service-to-service communication and transactions are logged using distributed tracing (e.g., Spring Cloud Sleuth, Zipkin, or Jaeger)
- **No Separate Audit Service**: Audit service has been removed to avoid redundancy with Keycloak's built-in audit logging

## Program & Report Management

- **Program/Report Codes**: Stored as user attributes in Keycloak (`user.attributes.programs` and `user.attributes.reports`)
- **Master Data Service**: A separate microservice (to be built) will manage the master data of all program and report codes
- **IAM Service**: Only manages assignment/removal of program/report codes to/from users via Keycloak APIs
- **No PostgreSQL**: Programs and reports are not stored in PostgreSQL, only as Keycloak user attributes

## Prerequisites

- Java 21 or higher
- Maven 3.9+
- Docker and Docker Compose
- Kubernetes cluster (for K8s deployment)
- kubectl (for K8s deployment)

## Project Structure

```
blmis-iam-poc/
├── api-gateway/              # Spring Cloud API Gateway
│   ├── filter/               # JWT validation, logging filters
│   ├── config/               # Rate limiting, circuit breaker config
│   └── controller/           # Fallback controllers
├── auth-service/             # Authentication service
│   ├── dto/                  # Login, Token, Password DTOs
│   ├── service/              # Auth service implementation
│   └── controller/           # Auth REST controllers
├── iam-service/              # Admin operations service
│   ├── dto/                  # User, Group, Role DTOs
│   ├── group/                # Group DTOs
│   ├── role/                 # Role DTOs
│   ├── service/              # All service implementations
│   └── controller/           # All REST controllers
├── common/                   # Shared common library
├── k8s/                      # Kubernetes manifests
├── keycloak/                 # Keycloak Dockerfile
├── docker-compose.yml        # Docker Compose for local development
└── pom.xml                   # Parent POM
```

## Local Development Setup

### 1. Start Infrastructure Services

```bash
cd blmis-iam-poc
docker-compose up -d keycloak-db postgres valkey keycloak
```

Wait for all services to be healthy (check with `docker-compose ps`).

### 2. Set Up Keycloak Realm and Clients

**IMPORTANT**: Before starting the microservices, you need to create the `blmis` realm and configure the two required clients.

#### Quick Setup (Using Script)

1. **Create the blmis realm** in Keycloak Admin Console:
   - Access: http://localhost:8080/auth
   - Login: admin/admin
   - Go to "Realm" → "Create Realm"
   - Name: `blmis`
   - Click "Create"

2. **Run the client creation script**:
   ```bash
   cd scripts
   ./create-keycloak-clients.sh
   ```

3. **Save the client secrets** displayed by the script.

4. **Update environment variables**:
   ```bash
   # In docker-compose.yml or .env file
   KEYCLOAK_ADMIN_CLIENT_SECRET=<blmis-admin-client-secret>
   KEYCLOAK_CLIENT_SECRET=<blmis-client-secret>
   ```

#### Manual Setup

See detailed instructions in `scripts/README-KEYCLOAK-CLIENTS.md`

**Required Clients:**
- **blmis-admin-client**: For IAM Service (admin operations)
- **blmis-client**: For Auth Service (user authentication)

### 3. Build and Start Microservices

```bash
# Build all services
mvn clean install -DskipTests

# Start services
docker-compose up -d
```

### 4. Access Services

- **API Gateway**: http://localhost:8080
- **Auth Service**: http://localhost:8082
- **IAM Service**: http://localhost:8081
- **Keycloak Admin Console**: http://localhost:8090/auth (admin/admin)

**Note**: Keycloak is accessible on port 8090 to avoid conflict with API Gateway (port 8080).

### 5. API Documentation

Swagger UI available at:
- Auth Service: http://localhost:8082/swagger-ui.html
- IAM Service: http://localhost:8081/swagger-ui.html

## API Endpoints

All endpoints are accessed through the API Gateway with versioning (`/api/v1/`).

### Authentication Endpoints (Auth Service)

**Base URL**: `http://localhost:8080/api/v1/auth/`

- `POST /api/v1/auth/login` - Login with username/password
- `GET /api/v1/auth/oauth2/authorize/ndi` - Initiate NDI OAuth flow
- `GET /api/v1/auth/oauth2/callback/ndi` - NDI OAuth callback
- `POST /api/v1/auth/signup/ndi` - Signup via NDI (first-time user)
- `POST /api/v1/auth/refresh` - Refresh access token
- `POST /api/v1/auth/password/forgot` - Request password reset
- `POST /api/v1/auth/password/reset` - Reset password

**Note**: Public endpoints (login, signup, forgot password) bypass JWT validation. All other endpoints require valid JWT token.

### IAM Endpoints (IAM Service)

**Base URL**: `http://localhost:8080/api/v1/iam/`

### User Management

- `POST /api/v1/iam/users?realmName={realm}` - Create user (requires JWT)
- `GET /api/v1/iam/users/{userId}?realmName={realm}` - Get user by ID (requires JWT)
- `GET /api/v1/iam/users/username/{username}?realmName={realm}` - Get user by username (requires JWT)
- `GET /api/v1/iam/users?realmName={realm}` - Get all users (requires JWT)
- `PUT /api/v1/iam/users/{userId}?realmName={realm}` - Update user (requires JWT)
- `DELETE /api/v1/iam/users/{userId}?realmName={realm}` - Delete user (requires JWT)
- `POST /api/v1/iam/users/{userId}/reset-password?realmName={realm}` - Reset password (requires JWT)

### Group Management

- `POST /api/v1/iam/groups?realmName={realm}` - Create group (requires JWT)
- `GET /api/v1/iam/groups/{groupId}?realmName={realm}` - Get group by ID (requires JWT)
- `GET /api/v1/iam/groups?realmName={realm}` - Get all groups (requires JWT)
- `PUT /api/v1/iam/groups/{groupId}?realmName={realm}` - Update group (requires JWT)
- `DELETE /api/v1/iam/groups/{groupId}?realmName={realm}` - Delete group (requires JWT)
- `POST /api/v1/iam/groups/{groupId}/members/{userId}?realmName={realm}` - Add user to group (requires JWT)
- `DELETE /api/v1/iam/groups/{groupId}/members/{userId}?realmName={realm}` - Remove user from group (requires JWT)
- `GET /api/v1/iam/groups/{groupId}/members?realmName={realm}` - Get group members (requires JWT)

### Role Management

- `POST /api/v1/iam/roles?realmName={realm}` - Create role (requires JWT)
- `GET /api/v1/iam/roles/{roleName}?realmName={realm}` - Get role by name (requires JWT)
- `GET /api/v1/iam/roles?realmName={realm}` - Get all roles (requires JWT)
- `PUT /api/v1/iam/roles/{roleName}?realmName={realm}` - Update role (requires JWT)
- `DELETE /api/v1/iam/roles/{roleName}?realmName={realm}` - Delete role (requires JWT)
- `POST /api/v1/iam/roles/{roleName}/composites?realmName={realm}` - Add composite roles (requires JWT)
- `DELETE /api/v1/iam/roles/{roleName}/composites?realmName={realm}` - Remove composite roles (requires JWT)

### Program/Report Assignment (User Attributes)

- `POST /api/v1/iam/users/{userId}/programs?realmName={realm}` - Add program codes to user (requires JWT)
- `DELETE /api/v1/iam/users/{userId}/programs?realmName={realm}` - Remove program codes from user (requires JWT)
- `GET /api/v1/iam/users/{userId}/programs?realmName={realm}` - Get user's program codes (requires JWT)
- `POST /api/v1/iam/users/{userId}/reports?realmName={realm}` - Add report codes to user (requires JWT)
- `DELETE /api/v1/iam/users/{userId}/reports?realmName={realm}` - Remove report codes from user (requires JWT)
- `GET /api/v1/iam/users/{userId}/reports?realmName={realm}` - Get user's report codes (requires JWT)

**Note**: Program and Report master data (definitions, codes, metadata) will be managed by a separate Master Data Service in the future.

## Kubernetes Deployment

### 1. Build Docker Images

```bash
# Build Keycloak image
docker build -t keycloak:local -f keycloak/Dockerfile .

# Build microservice images
mvn clean package -DskipTests
docker build -t api-gateway:latest -f api-gateway/Dockerfile .
docker build -t auth-service:latest -f auth-service/Dockerfile .
docker build -t iam-service:latest -f iam-service/Dockerfile .
```

### 2. Load Images to Kubernetes (for local K8s)

```bash
# For minikube
minikube image load keycloak:local
minikube image load api-gateway:latest
minikube image load auth-service:latest
minikube image load iam-service:latest
```

### 3. Deploy to Kubernetes

```bash
# Use the deployment script
./k8s/deploy-all.sh

# Or deploy manually
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/postgres-configmap.yaml
kubectl apply -f k8s/postgres-secret.yaml
kubectl apply -f k8s/postgres-pvc.yaml
kubectl apply -f k8s/postgres-deployment.yaml
kubectl apply -f k8s/valkey-deployment.yaml
kubectl apply -f k8s/keycloak-db-deployment.yaml
kubectl apply -f k8s/keycloak-deployment.yaml
kubectl apply -f k8s/auth-service-deployment.yaml
kubectl apply -f k8s/iam-service-deployment.yaml
kubectl apply -f k8s/api-gateway-deployment.yaml
```

### 4. Access Services in Kubernetes

```bash
# Port forward to access services
kubectl port-forward -n blmis-iam service/api-gateway 8080:80
kubectl port-forward -n blmis-iam service/keycloak 8080:8080
```

## Configuration

### Environment Variables

**API Gateway:**
- `REDIS_HOST`, `REDIS_PORT` - For rate limiting
- `KEYCLOAK_SERVER_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_PUBLIC_KEY` - For JWT validation

**Auth Service:**
- `REDIS_HOST`, `REDIS_PORT` - For caching
- `KEYCLOAK_SERVER_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET` - Keycloak connection
- `KEYCLOAK_ADMIN_USERNAME`, `KEYCLOAK_ADMIN_PASSWORD`, `KEYCLOAK_ADMIN_REALM`, `KEYCLOAK_ADMIN_CLIENT_ID` - Admin credentials
- `NDI_CLIENT_ID`, `NDI_CLIENT_SECRET`, `NDI_REDIRECT_URI` - NDI OAuth configuration
- `NDI_AUTHORIZATION_URI`, `NDI_TOKEN_URI`, `NDI_USER_INFO_URI` - NDI endpoints
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` - Email configuration for password reset

**IAM Service:**
- `REDIS_HOST`, `REDIS_PORT` - For caching
- `KEYCLOAK_SERVER_URL`, `KEYCLOAK_REALM` (blmis), `KEYCLOAK_CLIENT_ID` (blmis-admin-client), `KEYCLOAK_CLIENT_SECRET` - Keycloak connection
- `KEYCLOAK_ADMIN_USERNAME`, `KEYCLOAK_ADMIN_PASSWORD`, `KEYCLOAK_ADMIN_REALM` (master), `KEYCLOAK_ADMIN_CLIENT_ID` (admin-cli) - Admin credentials

**Note**: IAM Service and Auth Service do not use PostgreSQL. All data is stored in Keycloak.

### Keycloak Client Configuration

The system uses **two separate clients** in the `blmis` realm for security:

1. **blmis-admin-client** (Admin Client)
   - Used by: IAM Service
   - Purpose: Administrative operations (user, group, role CRUD)
   - Grant Types: Client Credentials, Resource Owner Password Credentials
   - Service Account: Enabled (with realm-admin role)

2. **blmis-client** (Normal API Client)
   - Used by: Auth Service
   - Purpose: User authentication (login, signup, token refresh)
   - Grant Types: Authorization Code, Resource Owner Password Credentials
   - Service Account: Disabled

See `scripts/README-KEYCLOAK-CLIENTS.md` for detailed setup instructions.

## Database Schema

The system uses PostgreSQL databases:
- `keycloak` - Keycloak IAM database (managed by Keycloak, stores all user data including attributes)

**Note**: Programs and Reports are stored as Keycloak user attributes (`user.attributes.programs` and `user.attributes.reports`), not in a separate database.

## API Gateway Features

### JWT Token Validation
- Validates JWT tokens before routing requests
- Extracts user information and adds to headers for downstream services
- Public endpoints bypass validation (login, signup, forgot password)

### Rate Limiting
- Per-user rate limiting (using user ID from JWT)
- Per-IP rate limiting (fallback for unauthenticated requests)
- Configurable rate limits per service:
  - Auth Service: 10 requests/second, burst: 20
  - IAM Service: 20 requests/second, burst: 40
  - Global default: 100 requests/second, burst: 200

### Circuit Breaker
- Resilience4j circuit breaker for service resilience
- Automatic fallback responses when services are unavailable
- Configurable thresholds (50% failure rate, 10s wait duration)

### Request/Response Logging
- Centralized logging of all requests/responses
- Request ID tracking
- Sensitive header filtering
- Request/response body logging (for debugging)

### API Versioning
- Versioned routes: `/api/v1/auth/**`, `/api/v1/iam/**`
- Legacy routes supported: `/api/auth/**`, `/api/iam/**` (redirected to v1)

## Caching

Valkey (Redis-compatible) is used for:
- Rate limiting (API Gateway)
- User data caching (IAM Service)
- Group/role data caching (IAM Service)
- Program/report data caching (IAM Service)

Cache TTL is set to 10 minutes (600000ms) by default.

## Monitoring

All services expose actuator endpoints:
- Health: `/actuator/health`
- Metrics: `/actuator/metrics`
- Info: `/actuator/info`

## Troubleshooting

### Keycloak not starting
- Check PostgreSQL connection: `docker-compose logs keycloak-db`
- Verify environment variables
- Check logs: `docker-compose logs keycloak`
- Ensure database is healthy: `docker-compose ps keycloak-db`

### Services can't connect to Keycloak
- Ensure Keycloak is healthy: `curl http://localhost:8090/auth/health/ready`
- Check Keycloak admin credentials (admin/admin)
- Verify network connectivity: Services use `http://keycloak:8080/auth` (internal), external access is `http://localhost:8090/auth`
- **Ensure blmis realm exists**: Check in Keycloak Admin Console at http://localhost:8090/auth
- **Verify clients are created**: Check that `blmis-admin-client` and `blmis-client` exist in `blmis` realm
- **Check client secrets**: Ensure `KEYCLOAK_CLIENT_SECRET` and `KEYCLOAK_ADMIN_CLIENT_SECRET` are set correctly in .env file

### Database connection issues
- Verify PostgreSQL is running
- Check database credentials
- Ensure databases are created

## Development

### Running Tests

```bash
mvn test
```

### Building Individual Services

```bash
mvn clean package -pl iam-service -am
```

## License

This is a POC implementation for BLMIS project.

## Support

For issues and questions, please contact the development team.
# blmis-iam-poc
