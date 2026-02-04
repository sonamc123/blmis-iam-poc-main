#!/bin/bash

# Build script that ensures Java 21 is used
set -e

# Set JAVA_HOME to Java 21
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

echo "Using Java: $JAVA_HOME"
java -version
echo ""

echo "Building all microservices..."
mvn clean package -DskipTests "$@"

echo ""
echo "=== Build Artifacts ==="
for service in api-gateway auth-service iam-service; do
    jar="$service/target/$service-1.0.0-SNAPSHOT.jar"
    if [ -f "$jar" ]; then
        main=$(unzip -p "$jar" META-INF/MANIFEST.MF 2>&1 | grep "Main-Class" | cut -d: -f2 | tr -d ' ')
        echo "✓ $service: $main"
    else
        echo "✗ $service: Not found"
    fi
done

