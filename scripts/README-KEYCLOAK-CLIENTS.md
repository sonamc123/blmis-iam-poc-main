# Keycloak Client Setup Guide

This guide explains how to set up the two required clients in the `blmis` realm.

## Required Clients

### 1. blmis-admin-client (Admin Client)
- **Purpose**: Administrative operations (user, group, role management)
- **Used by**: IAM Service
- **Type**: Confidential (with client secret)
- **Grant Types**: 
  - Client Credentials (for service account)
  - Resource Owner Password Credentials (for admin user login)
- **Service Account**: Enabled (with realm-admin role)

### 2. blmis-client (Normal API Client)
- **Purpose**: User authentication (login, signup, token refresh)
- **Used by**: Auth Service
- **Type**: Confidential (with client secret)
- **Grant Types**:
  - Authorization Code (for OAuth flows)
  - Resource Owner Password Credentials (for login)
- **Service Account**: Disabled

## Setup Methods

### Method 1: Using the Script (Recommended)

1. **Start Keycloak**:
   ```bash
   docker-compose up -d keycloak
   ```

2. **Wait for Keycloak to be ready**:
   ```bash
   # Check health
   curl http://localhost:8080/auth/health/ready
   ```

3. **Create the blmis realm** (if not already created):
   - Access Keycloak Admin Console: http://localhost:8080/auth
   - Login with admin/admin
   - Go to "Realm" → "Create Realm"
   - Name: `blmis`
   - Click "Create"

4. **Run the client creation script**:
   ```bash
   cd scripts
   ./create-keycloak-clients.sh
   ```

   Or with custom values:
   ```bash
   KEYCLOAK_URL=http://localhost:8080/auth \
   ADMIN_USERNAME=admin \
   ADMIN_PASSWORD=admin \
   REALM_NAME=blmis \
   ./create-keycloak-clients.sh
   ```

5. **Save the client secrets** displayed by the script.

### Method 2: Manual Setup via Keycloak Admin Console

#### Create blmis-admin-client

1. Go to Keycloak Admin Console: http://localhost:8080/auth
2. Select `blmis` realm
3. Go to **Clients** → **Create client**
4. Configure:
   - **Client ID**: `blmis-admin-client`
   - **Client type**: `OpenID Connect`
   - Click **Next**
5. **Capability config**:
   - ✅ Client authentication: **ON**
   - ✅ Authorization: **OFF** (unless needed)
   - ✅ Standard flow: **ON**
   - ✅ Direct access grants: **ON**
   - ✅ Service accounts roles: **ON**
   - ✅ OAuth 2.0 Device Authorization Grant: **OFF**
   - ✅ OIDC CIBA Grant: **OFF**
   - Click **Next**
6. **Login settings**:
   - **Valid redirect URIs**: Leave empty or add your redirect URIs
   - **Web origins**: Leave empty or add `*` for development
   - Click **Save**
7. **Get the client secret**:
   - Go to **Credentials** tab
   - Copy the **Client secret**
8. **Configure service account roles**:
   - Go to **Service account roles** tab
   - Click **Assign role**
   - Filter by realm roles
   - Select `realm-admin` role
   - Click **Assign**

#### Create blmis-client

1. Go to **Clients** → **Create client**
2. Configure:
   - **Client ID**: `blmis-client`
   - **Client type**: `OpenID Connect`
   - Click **Next**
3. **Capability config**:
   - ✅ Client authentication: **ON**
   - ✅ Authorization: **OFF**
   - ✅ Standard flow: **ON**
   - ✅ Direct access grants: **ON**
   - ✅ Service accounts roles: **OFF**
   - Click **Next**
4. **Login settings**:
   - **Valid redirect URIs**: `http://localhost:8080/api/v1/auth/oauth2/callback/ndi`
   - **Web origins**: `*` (for development)
   - Click **Save**
5. **Get the client secret**:
   - Go to **Credentials** tab
   - Copy the **Client secret**

### Method 3: Using Keycloak REST API

See the `create-keycloak-clients.sh` script for the REST API approach.

## Configuration

After creating the clients, update your configuration:

### Environment Variables

**IAM Service**:
```yaml
KEYCLOAK_REALM: blmis
KEYCLOAK_CLIENT_ID: blmis-admin-client
KEYCLOAK_CLIENT_SECRET: <client-secret-from-keycloak>
KEYCLOAK_ADMIN_USERNAME: admin
KEYCLOAK_ADMIN_PASSWORD: admin
KEYCLOAK_ADMIN_REALM: master
KEYCLOAK_ADMIN_CLIENT_ID: admin-cli
```

**Auth Service**:
```yaml
KEYCLOAK_REALM: blmis
KEYCLOAK_CLIENT_ID: blmis-client
KEYCLOAK_CLIENT_SECRET: <client-secret-from-keycloak>
KEYCLOAK_ADMIN_USERNAME: admin
KEYCLOAK_ADMIN_PASSWORD: admin
KEYCLOAK_ADMIN_REALM: master
KEYCLOAK_ADMIN_CLIENT_ID: admin-cli
```

### Docker Compose

Update `.env` file or environment variables:
```bash
KEYCLOAK_ADMIN_CLIENT_SECRET=<blmis-admin-client-secret>
KEYCLOAK_CLIENT_SECRET=<blmis-client-secret>
```

### Kubernetes

Create secrets:
```bash
kubectl create secret generic keycloak-secrets \
  --from-literal=admin-client-secret=<blmis-admin-client-secret> \
  --from-literal=client-secret=<blmis-client-secret> \
  --from-literal=admin-password=admin \
  -n blmis-iam
```

## Verification

### Test Admin Client (blmis-admin-client)

```bash
# Get token using client credentials (service account)
curl -X POST "http://localhost:8080/auth/realms/blmis/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials" \
  -d "client_id=blmis-admin-client" \
  -d "client_secret=<client-secret>"
```

### Test Normal Client (blmis-client)

```bash
# Get token using password grant
curl -X POST "http://localhost:8080/auth/realms/blmis/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=blmis-client" \
  -d "client_secret=<client-secret>" \
  -d "username=testuser" \
  -d "password=testpassword"
```

## Troubleshooting

### Client not found
- Ensure the `blmis` realm exists
- Check client ID spelling
- Verify you're in the correct realm

### Invalid client secret
- Regenerate client secret in Keycloak Admin Console
- Update configuration with new secret

### Service account has no permissions
- Go to **Clients** → **blmis-admin-client** → **Service account roles**
- Assign `realm-admin` role
- Or assign specific roles needed for operations

### Authentication failed
- Verify client secret is correct
- Check client authentication is enabled
- Ensure grant types are enabled for the client

## Security Best Practices

1. **Store secrets securely**: Use secrets management (Vault, Kubernetes secrets, etc.)
2. **Rotate secrets regularly**: Change client secrets periodically
3. **Limit service account permissions**: Only assign necessary roles
4. **Use HTTPS in production**: Never use HTTP for Keycloak in production
5. **Monitor client usage**: Check Keycloak audit logs regularly
6. **Separate environments**: Use different clients for dev/staging/prod

