#!/bin/bash
# Montaj - demo requests. All requests go through the API Gateway (port 8080).
# Run after:  docker compose up -d --build   (wait about 1 minute until all services register)
G=http://localhost:8080

echo "1) Create an order (POST /api/orders)"
curl -s -X POST $G/api/orders -H "Content-Type: application/json" -d '{
  "clientName": "Khalid",
  "clientContact": "+966500000000",
  "serviceType": "MOTION_GRAPHICS",
  "startStage": "Idea",
  "purpose": "60-second explainer for a new residential project",
  "targetAudience": "Families in Riyadh",
  "durationSeconds": 60,
  "referenceLinks": "https://youtu.be/example",
  "focusPoints": "Saudi dialect voice-over",
  "deadline": "2027-01-15"
}'
echo; echo

echo "2) Read the order (GET /api/orders/1)"
curl -s $G/api/orders/1
echo; echo

echo "3) Create a stage for order 1 (POST /api/stages) - Stage Service checks the order in Order Service"
curl -s -X POST $G/api/stages -H "Content-Type: application/json" -d '{"orderId": 1, "name": "Script", "sequenceNo": 1}'
echo; echo

echo "4) Try to create a stage for an order that does not exist (expected: 404)"
curl -s -X POST $G/api/stages -H "Content-Type: application/json" -d '{"orderId": 99, "name": "Script", "sequenceNo": 1}'
echo; echo

echo "5) Read the stages of order 1 (GET /api/stages?orderId=1)"
curl -s "$G/api/stages?orderId=1"
echo; echo

echo "6) Read a stage with its order details from Order Service (GET /api/stages/1/details)"
curl -s $G/api/stages/1/details
echo
