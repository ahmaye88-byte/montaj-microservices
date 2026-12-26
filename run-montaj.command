#!/bin/bash
# Montaj - start everything with Docker Desktop (double-click this file)
cd "$(dirname "$0")"
export PATH="/usr/local/bin:/opt/homebrew/bin:/Applications/Docker.app/Contents/Resources/bin:$PATH"
if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is not installed on this Mac. Install Docker Desktop from https://www.docker.com/products/docker-desktop/ then run this file again."
  exit 1
fi
open -a Docker 2>/dev/null
echo "Waiting for Docker Desktop..."
until docker info >/dev/null 2>&1; do sleep 3; done
docker compose up -d --build
echo
docker compose ps
echo
echo "Open: http://localhost:8080   |   Eureka: http://localhost:8761   |   Templates: http://localhost:8080/api/templates"
