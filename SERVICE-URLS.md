# BLMIS IAM POC - Service URLs Reference

## 1. API Gateway
**Base URL:** `http://localhost:8080`

- **Health Check:** http://localhost:8080/actuator/health
- **API Docs (JSON):** http://localhost:8080/v3/api-docs
- **Metrics:** http://localhost:8080/actuator/metrics

### API Gateway Routes:
- **Auth Service (v1):** http://localhost:8080/api/v1/auth/**
- **IAM Service (v1):** http://localhost:8080/api/v1/iam/**
- **Legacy Auth:** http://localhost:8080/api/auth/**
- **Legacy IAM:** http://localhost:8080/api/iam/**

---

## 2. Auth Service (Direct Access)
**Base URL:** `http://localhost:8082`

- **Health Check:** http://localhost:8082/actuator/health
- **Swagger UI:** http://localhost:8082/swagger-ui/index.html
- **API Docs (JSON):** http://localhost:8082/v3/api-docs
- **Metrics:** http://localhost:8082/actuator/metrics

### Auth Service Endpoints (via API Gateway):
- **Login:** `POST http://localhost:8080/api/v1/auth/login`
- **NDI OAuth Initiate:** `GET http://localhost:8080/api/v1/auth/oauth2/authorize/ndi`
- **NDI OAuth Callback:** `GET http://localhost:8080/api/v1/auth/oauth2/callback/ndi`
- **NDI Signup:** `POST http://localhost:8080/api/v1/auth/signup/ndi`
- **Refresh Token:** `POST http://localhost:8080/api/v1/auth/refresh`
- **Forgot Password:** `POST http://localhost:8080/api/v1/auth/password/forgot`
- **Reset Password:** `POST http://localhost:8080/api/v1/auth/password/reset`

**Note:** Swagger documentation shows gateway URLs (`http://localhost:8080/api/v1/auth/**`)

---

## 3. IAM Service (Direct Access)
**Base URL:** `http://localhost:8081`

- **Health Check:** http://localhost:8081/actuator/health
- **Swagger UI:** http://localhost:8081/swagger-ui/index.html
- **API Docs (JSON):** http://localhost:8081/v3/api-docs
- **Metrics:** http://localhost:8081/actuator/metrics

### IAM Service Endpoints (via API Gateway):

#### User Management:
- **Get All Users:** `GET http://localhost:8080/api/v1/iam/users?realmName=blmis`
- **Get User by ID:** `GET http://localhost:8080/api/v1/iam/users/{userId}?realmName=blmis`
- **Get User by Username:** `GET http://localhost:8080/api/v1/iam/users/username/{username}?realmName=blmis`
- **Create User:** `POST http://localhost:8080/api/v1/iam/users?realmName=blmis`
- **Update User:** `PUT http://localhost:8080/api/v1/iam/users/{userId}?realmName=blmis`
- **Delete User:** `DELETE http://localhost:8080/api/v1/iam/users/{userId}?realmName=blmis`
- **Reset User Password:** `POST http://localhost:8080/api/v1/iam/users/{userId}/reset-password?realmName=blmis`

#### User Programs:
- **Get User Programs:** `GET http://localhost:8080/api/v1/iam/users/{userId}/programs?realmName=blmis`
- **Add Programs:** `POST http://localhost:8080/api/v1/iam/users/{userId}/programs?realmName=blmis`
- **Remove Programs:** `DELETE http://localhost:8080/api/v1/iam/users/{userId}/programs?realmName=blmis`

#### User Reports:
- **Get User Reports:** `GET http://localhost:8080/api/v1/iam/users/{userId}/reports?realmName=blmis`
- **Add Reports:** `POST http://localhost:8080/api/v1/iam/users/{userId}/reports?realmName=blmis`
- **Remove Reports:** `DELETE http://localhost:8080/api/v1/iam/users/{userId}/reports?realmName=blmis`

#### Group Management:
- **Get All Groups:** `GET http://localhost:8080/api/v1/iam/groups?realmName=blmis`
- **Get Group by ID:** `GET http://localhost:8080/api/v1/iam/groups/{groupId}?realmName=blmis`
- **Create Group:** `POST http://localhost:8080/api/v1/iam/groups?realmName=blmis`
- **Update Group:** `PUT http://localhost:8080/api/v1/iam/groups/{groupId}?realmName=blmis`
- **Delete Group:** `DELETE http://localhost:8080/api/v1/iam/groups/{groupId}?realmName=blmis`
- **Get Group Members:** `GET http://localhost:8080/api/v1/iam/groups/{groupId}/members?realmName=blmis`
- **Add User to Group:** `POST http://localhost:8080/api/v1/iam/groups/{groupId}/members/{userId}?realmName=blmis`
- **Remove User from Group:** `DELETE http://localhost:8080/api/v1/iam/groups/{groupId}/members/{userId}?realmName=blmis`

#### Role Management:
- **Get All Roles:** `GET http://localhost:8080/api/v1/iam/roles?realmName=blmis`
- **Get Role by Name:** `GET http://localhost:8080/api/v1/iam/roles/{roleName}?realmName=blmis`
- **Create Role:** `POST http://localhost:8080/api/v1/iam/roles?realmName=blmis`
- **Update Role:** `PUT http://localhost:8080/api/v1/iam/roles/{roleName}?realmName=blmis`
- **Delete Role:** `DELETE http://localhost:8080/api/v1/iam/roles/{roleName}?realmName=blmis`
- **Add Composite Roles:** `POST http://localhost:8080/api/v1/iam/roles/{roleName}/composites?realmName=blmis`
- **Remove Composite Roles:** `DELETE http://localhost:8080/api/v1/iam/roles/{roleName}/composites?realmName=blmis`

**Note:** Swagger documentation shows gateway URLs (`http://localhost:8080/api/v1/iam/**`)

---

## 4. Keycloak
**Admin Console:** http://localhost:8090/auth

- **Admin Username:** `admin`
- **Admin Password:** `admin`
- **Realm:** `blmis` (created automatically)
- **Master Realm:** `master` (default)

### Keycloak Clients:
- **blmis-admin-client:** Used by IAM Service for admin operations
- **blmis-client:** Used by Auth Service for user authentication

### Keycloak REST API:
- **Token Endpoint:** http://localhost:8090/auth/realms/blmis/protocol/openid-connect/token
- **Admin API:** http://localhost:8090/auth/admin/realms/blmis/**

---

## 5. Infrastructure Services

### PostgreSQL (Keycloak Database)
- **Host:** `localhost`
- **Port:** `5433`
- **Database:** `keycloak`
- **Username:** `keycloak`
- **Password:** `keycloak`

### PostgreSQL (General Purpose)
- **Host:** `localhost`
- **Port:** `5432`
- **Database:** `blmis`
- **Username:** `blmis`
- **Password:** `blmis`

### Valkey (Redis-compatible Cache)
- **Host:** `localhost`
- **Port:** `6379`
- **Password:** (none - currently disabled)

---

## Quick Access Summary

### Swagger UI:
- **Auth Service:** http://localhost:8082/swagger-ui/index.html
- **IAM Service:** http://localhost:8081/swagger-ui/index.html

### Health Checks:
- **API Gateway:** http://localhost:8080/actuator/health
- **Auth Service:** http://localhost:8082/actuator/health
- **IAM Service:** http://localhost:8081/actuator/health

### Keycloak:
- **Admin Console:** http://localhost:8090/auth
- **Login:** Use `admin` / `admin` credentials

---

## Notes:
1. All services are running in Docker containers
2. Redis/Valkey caching is currently disabled for POC testing
3. Circuit Breaker and Rate Limiting are temporarily disabled
4. Mail health checks are disabled
5. Use `realmName=blmis` query parameter for all IAM service endpoints
6. **Swagger documentation shows API Gateway URLs** - All endpoints in Swagger UI use `http://localhost:8080/api/v1/auth/**` or `http://localhost:8080/api/v1/iam/**` as the base path

