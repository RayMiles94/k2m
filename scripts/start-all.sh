#!/usr/bin/env bash
# Starts all 5 apps in the background. Logs: ./logs/<name>.log, PIDs: ./logs/pids
set -e
cd "$(dirname "$0")/.."
mkdir -p logs; : > logs/pids

start() {
  local name=$1
  local jar
  jar=$(ls "$name"/target/"$name"-*.jar | grep -v original | head -n1)
  echo "Starting $name ..."
  nohup java -jar "$jar" > "logs/$name.log" 2>&1 &
  echo $! >> logs/pids
}

start eureka-server
echo "Waiting for Eureka (15s) ..."; sleep 15
start order-service
start inventory-service
start notification-service
sleep 10
start api-gateway
echo "All started. Eureka dashboard: http://localhost:8761"
