# Docker Compose Setup Guide

This guide will help you set up and run the entire BLMIS IAM POC using Docker Compose.

## Prerequisites

- Docker and Docker Compose installed
- At least 4GB RAM available
- Ports available: 8080, 8081, 8082, 8090, 5432, 5433, 6379

## Quick Start

### 1. Clone and Navigate

```bash
cd blmis-iam-poc
```

### 2. Create Environment File (Optional)

```bash
cp .env.example .env
# Edit .env and add your Keycloak client secrets (see step 4)
```

### 3. Start Infrastructure Services

```bash
# Start databases and Keycloak first
docker-compose up -d keycloak-db postgres valkey keycloak
```

Wait for services to be healthy (check with `docker-compose ps`).

### 4. Set Up Keycloak Realm and Clients

#### Option A: Using Script (Recommended)

1. **Access Keycloak Admin Console**: http://localhost:8090/auth
   - Username: `admin`
   - Password: `admin`

2. **Create blmis realm**:
   - Go to "Realm" dropdown (top left)
   - Click "Create Realm"
   - Name: `blmis`
   - Click "Create"

3. **Run client creation script**:
   ```bash
   cd scripts
   chmod +x create-keycloak-clients.sh
   ./create-keycloak-clients.sh
   ```

4. **Save the client secrets** displayed by the script.

5. **Update .env file** with the secrets:
   ```bash
   KEYCLOAK_CLIENT_SECRET=<blmis-client-secret>
   KEYCLOAK_ADMIN_CLIENT_SECRET=<blmis-admin-client-secret>
   ```

#### Option B: Manual Setup

See `scripts/README-KEYCLOAK-CLIENTS.md` for detailed manual setup instructions.

### 5. Start All Services

```bash
# Build and start all services
docker-compose up -d --build
```

### 6. Verify Services

```bash
# Check service status
docker-compose ps

# Check logs
docker-compose logs -f

# Check specific service logs
docker-compose logs -f keycloak
docker-compose logs -f api-gateway
docker-compose logs -f auth-service
docker-compose logs -f iam-service
```

## Service URLs

| Service | URL | Description |
|---------|-----|-------------|
| API Gateway | http://localhost:8080 | Main entry point |
| Keycloak Admin | http://localhost:8090/auth | Keycloak Admin Console |
| Auth Service | http://localhost:8082 | Direct access (for debugging) |
| IAM Service | http://localhost:8081 | Direct access (for debugging) |

## Database Connections

### Keycloak Database
- **Service**: `keycloak-db`
- **Type**: PostgreSQL 16
- **Port**: 5433 (host) → 5432 (container)
- **Database**: `keycloak`
- **User**: `keycloak`
- **Password**: `keycloak`
- **Connection**: `jdbc:postgresql://keycloak-db:5432/keycloak`

### PostgreSQL (Future Use)
- **Service**: `postgres`
- **Type**: PostgreSQL 16
- **Port**: 5432
- **User**: `postgres`
- **Password**: `postgres`
- **Note**: Currently not used by services (all data in Keycloak)

### Valkey (Redis)
- **Service**: `valkey`
- **Type**: Valkey 7.2 (Redis-compatible)
- **Port**: 6379
- **Used by**: All services for caching and rate limiting

## Network Configuration

All services are on the `blmis-network` bridge network:
- Services can communicate using service names (e.g., `http://keycloak:8080`)
- No external network access required for inter-service communication

## Health Checks

All services have health checks configured:
- **Keycloak**: `/auth/health/ready`
- **API Gateway**: `/actuator/health`
- **Auth Service**: `/actuator/health`
- **IAM Service**: `/actuator/health`

Check health:
```bash
# All services
docker-compose ps

# Specific service
curl http://localhost:8080/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8081/actuator/health
```

## Troubleshooting

### Services Won't Start

1. **Check port conflicts**:
   ```bash
   # Check if ports are in use
   lsof -i :8080
   lsof -i :8081
   lsof -i :8082
   lsof -i :8090
   ```

2. **Check logs**:
   ```bash
   docker-compose logs <service-name>
   ```

3. **Rebuild services**:
   ```bash
   docker-compose up -d --build --force-recreate
   ```

### Keycloak Connection Issues

1. **Verify Keycloak is healthy**:
   ```bash
   curl http://localhost:8090/auth/health/ready
   ```

2. **Check database connection**:
   ```bash
   docker-compose logs keycloak | grep -i database
   ```

3. **Verify Keycloak database**:
   ```bash
   docker-compose exec keycloak-db psql -U keycloak -d keycloak -c "\dt"
   ```

### Service Can't Connect to Keycloak

1. **Verify Keycloak URL**:
   - Services use: `http://keycloak:8080/auth` (internal)
   - External access: `http://localhost:8090/auth`

2. **Check network**:
   ```bash
   docker network inspect blmis-iam-poc_blmis-network
   ```

3. **Verify Keycloak is on network**:
   ```bash
   docker-compose exec api-gateway ping keycloak
   ```

### Client Secret Issues

1. **Verify clients exist**:
   - Go to Keycloak Admin Console
   - Select `blmis` realm
   - Go to "Clients"
   - Verify `blmis-client` and `blmis-admin-client` exist

2. **Get client secrets**:
   - Go to Client → "Credentials" tab
   - Copy the "Client secret"

3. **Update .env file** and restart services:
   ```bash
   docker-compose restart auth-service iam-service
   ```

### Database Connection Issues

1. **Check database is running**:
   ```bash
   docker-compose ps keycloak-db
   ```

2. **Test database connection**:
   ```bash
   docker-compose exec keycloak-db psql -U keycloak -d keycloak -c "SELECT 1;"
   ```

3. **Check database logs**:
   ```bash
   docker-compose logs keycloak-db
   ```

## Stopping Services

```bash
# Stop all services
docker-compose down

# Stop and remove volumes (WARNING: deletes all data)
docker-compose down -v

# Stop specific service
docker-compose stop <service-name>
```

## Restarting Services

```bash
# Restart all services
docker-compose restart

# Restart specific service
docker-compose restart <service-name>

# Rebuild and restart
docker-compose up -d --build
```

## Cleanup

```bash
# Stop and remove containers
docker-compose down

# Remove volumes (deletes all data)
docker-compose down -v

# Remove images
docker-compose down --rmi all

# Full cleanup (containers, volumes, images)
docker-compose down -v --rmi all
```

## Next Steps

After services are running:

1. **Test API Gateway**: http://localhost:8080/actuator/health
2. **Access Swagger UI**:
   - Auth Service: http://localhost:8082/swagger-ui.html
   - IAM Service: http://localhost:8081/swagger-ui.html
3. **Create test user** via IAM Service API
4. **Test authentication** via Auth Service API

## Production Considerations

For production deployment:

1. **Change default passwords**:
   - Keycloak admin password
   - Database passwords
   - Client secrets

2. **Use secrets management**:
   - Don't store secrets in .env file
   - Use Docker secrets or external secret management

3. **Enable HTTPS**:
   - Configure SSL/TLS certificates
   - Update Keycloak hostname settings

4. **Resource limits**:
   - Add resource limits to services
   - Monitor resource usage

5. **Backup strategy**:
   - Regular database backups
   - Keycloak export/import

