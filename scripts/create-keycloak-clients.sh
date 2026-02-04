#!/bin/bash

# Script to create Keycloak clients in the blmis realm
# This script should be run after Keycloak is started and the blmis realm is created

set -e

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8080/auth}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-admin}"
REALM_NAME="${REALM_NAME:-blmis}"

echo "Creating Keycloak clients in realm: $REALM_NAME"
echo "Keycloak URL: $KEYCLOAK_URL"

# Get admin token from master realm
echo "Getting admin token..."
ADMIN_TOKEN=$(curl -s -X POST "$KEYCLOAK_URL/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "username=$ADMIN_USERNAME" \
  -d "password=$ADMIN_PASSWORD" \
  -d "grant_type=password" \
  -d "client_id=admin-cli" | jq -r '.access_token')

if [ "$ADMIN_TOKEN" == "null" ] || [ -z "$ADMIN_TOKEN" ]; then
  echo "ERROR: Failed to get admin token"
  exit 1
fi

echo "Admin token obtained successfully"

# Function to create a client
create_client() {
  local CLIENT_ID=$1
  local CLIENT_NAME=$2
  local DESCRIPTION=$3
  local IS_PUBLIC=$4
  local ENABLE_SERVICE_ACCOUNT=$5
  local ENABLE_DIRECT_ACCESS=$6

  echo ""
  echo "Creating client: $CLIENT_ID ($CLIENT_NAME)"

  # Check if client already exists
  EXISTING_CLIENT=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM_NAME/clients?clientId=$CLIENT_ID" \
    -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id // empty')

  if [ -n "$EXISTING_CLIENT" ]; then
    echo "Client $CLIENT_ID already exists, skipping creation"
    return
  fi

  # Generate client secret if not public
  CLIENT_SECRET=""
  if [ "$IS_PUBLIC" == "false" ]; then
    CLIENT_SECRET=$(openssl rand -hex 16)
  fi

  # Create client configuration
  CLIENT_CONFIG=$(cat <<EOF
{
  "clientId": "$CLIENT_ID",
  "name": "$CLIENT_NAME",
  "description": "$DESCRIPTION",
  "enabled": true,
  "publicClient": $IS_PUBLIC,
  "clientAuthenticatorType": "client-secret",
  "secret": "$CLIENT_SECRET",
  "standardFlowEnabled": true,
  "directAccessGrantsEnabled": $ENABLE_DIRECT_ACCESS,
  "serviceAccountsEnabled": $ENABLE_SERVICE_ACCOUNT,
  "implicitFlowEnabled": false,
  "protocol": "openid-connect",
  "defaultClientScopes": ["openid", "profile", "email", "roles"],
  "optionalClientScopes": ["address", "phone", "offline_access"],
  "attributes": {
    "access.token.lifespan": "3600",
    "client.secret.creation.time": "$(date +%s)"
  }
}
EOF
)

  # Create the client
  RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$KEYCLOAK_URL/admin/realms/$REALM_NAME/clients" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d "$CLIENT_CONFIG")

  HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
  BODY=$(echo "$RESPONSE" | head -n-1)

  if [ "$HTTP_CODE" == "201" ]; then
    echo "✓ Client $CLIENT_ID created successfully"
    if [ "$IS_PUBLIC" == "false" ] && [ -n "$CLIENT_SECRET" ]; then
      echo "  Client Secret: $CLIENT_SECRET"
      echo "  IMPORTANT: Save this secret securely!"
    fi
  else
    echo "✗ Failed to create client $CLIENT_ID"
    echo "  HTTP Code: $HTTP_CODE"
    echo "  Response: $BODY"
    exit 1
  fi

  # If service account is enabled, assign roles
  if [ "$ENABLE_SERVICE_ACCOUNT" == "true" ]; then
    echo "  Configuring service account roles..."
    
    # Get the client ID (UUID)
    CLIENT_UUID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM_NAME/clients?clientId=$CLIENT_ID" \
      -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')

    # Get service account user ID
    SERVICE_ACCOUNT_USER=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM_NAME/clients/$CLIENT_UUID/service-account-user" \
      -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

    if [ -n "$SERVICE_ACCOUNT_USER" ] && [ "$SERVICE_ACCOUNT_USER" != "null" ]; then
      # Assign realm-admin role to service account (for admin operations)
      REALM_ADMIN_ROLE=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM_NAME/roles/realm-admin" \
        -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

      if [ -n "$REALM_ADMIN_ROLE" ] && [ "$REALM_ADMIN_ROLE" != "null" ]; then
        curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM_NAME/users/$SERVICE_ACCOUNT_USER/role-mappings/realm" \
          -H "Authorization: Bearer $ADMIN_TOKEN" \
          -H "Content-Type: application/json" \
          -d "[{\"id\":\"$REALM_ADMIN_ROLE\",\"name\":\"realm-admin\"}]" > /dev/null
        echo "  ✓ Assigned realm-admin role to service account"
      fi
    fi
  fi
}

# Create blmis-admin-client (Admin Client)
create_client \
  "blmis-admin-client" \
  "BLMIS Admin Client" \
  "Admin client for IAM Service to perform administrative operations (user, group, role management)" \
  "false" \
  "true" \
  "true"

# Create blmis-client (Normal API Client) - if it doesn't exist
create_client \
  "blmis-client" \
  "BLMIS API Client" \
  "Normal API client for Auth Service to handle user authentication (login, signup, token refresh)" \
  "false" \
  "false" \
  "true"

echo ""
echo "=========================================="
echo "Client creation completed!"
echo "=========================================="
echo ""
echo "Summary:"
echo "  - blmis-admin-client: For IAM Service admin operations"
echo "  - blmis-client: For Auth Service user authentication"
echo ""
echo "Next steps:"
echo "  1. Save the client secrets securely"
echo "  2. Update your application configuration with the client secrets"
echo "  3. For blmis-admin-client, ensure the service account has appropriate roles"
echo ""

