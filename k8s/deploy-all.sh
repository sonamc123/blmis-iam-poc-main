#!/bin/bash

set -e

echo "Deploying BLMIS IAM POC to Kubernetes..."

# Create namespace
echo "Creating namespace..."
kubectl apply -f k8s/namespace.yaml

# Deploy PostgreSQL configuration
echo "Deploying PostgreSQL configuration..."
kubectl apply -f k8s/postgres-configmap.yaml
kubectl apply -f k8s/postgres-secret.yaml
kubectl apply -f k8s/postgres-init-configmap.yaml
kubectl apply -f k8s/postgres-pvc.yaml
kubectl apply -f k8s/postgres-deployment.yaml

# Deploy Keycloak database
echo "Deploying Keycloak database..."
kubectl apply -f k8s/keycloak-db-deployment.yaml

# Deploy Valkey
echo "Deploying Valkey..."
kubectl apply -f k8s/valkey-deployment.yaml

# Wait for infrastructure
echo "Waiting for infrastructure to be ready..."
kubectl wait --for=condition=ready pod -l app=postgres -n blmis-iam --timeout=300s || true
kubectl wait --for=condition=ready pod -l app=keycloak-db -n blmis-iam --timeout=300s || true
kubectl wait --for=condition=ready pod -l app=valkey -n blmis-iam --timeout=300s || true

# Deploy Keycloak
echo "Deploying Keycloak..."
kubectl apply -f k8s/keycloak-deployment.yaml

# Wait for Keycloak
echo "Waiting for Keycloak to be ready (this may take a few minutes)..."
kubectl wait --for=condition=ready pod -l app=keycloak -n blmis-iam --timeout=600s || true

# Deploy microservices
echo "Deploying microservices..."
kubectl apply -f k8s/auth-service-deployment.yaml
kubectl apply -f k8s/iam-service-deployment.yaml
kubectl apply -f k8s/api-gateway-deployment.yaml

echo "Deployment complete!"
echo ""
echo "To access services, use port-forwarding:"
echo "  kubectl port-forward -n blmis-iam service/api-gateway 8080:80"
echo "  kubectl port-forward -n blmis-iam service/keycloak 8080:8080"

