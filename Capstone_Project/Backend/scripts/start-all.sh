#!/bin/bash
# Starts the whole backend (Mac / Linux). Start MySQL and Kafka first (see ../README.md).
# Usage: bash scripts/start-all.sh        stop with: bash scripts/stop-all.sh
# If your MySQL login is not root/root:  DB_USER=... DB_PASSWORD=... bash scripts/start-all.sh
cd "$(dirname "$0")/.." || exit 1
mkdir -p logs

for port in 3306 9092; do
  (exec 3<>/dev/tcp/localhost/$port) 2>/dev/null || { echo "Nothing is listening on port $port. Start MySQL (3306) and Kafka (9092) first."; exit 1; }
done

echo "Building..."
sh ./mvnw -q -DskipTests package || exit 1

start() {  # start <module> <port>
  echo "Starting $1 on port $2"
  nohup java -Xmx256m -jar "$1/target/$1-1.0.0.jar" > "logs/$1.log" 2>&1 &
  echo $! >> logs/pids
}
wait_for() {  # wait_for <port> <module>
  for _ in $(seq 1 300); do curl -s -o /dev/null "http://localhost:$1/actuator/health" && return; sleep 2; done
  echo "$2 did not start, see logs/$2.log"; exit 1
}

: > logs/pids
start eureka-server 8761
for _ in $(seq 1 60); do curl -s -o /dev/null http://localhost:8761 && break; sleep 2; done
start auth-service 8081
start customer-service 8082
start account-service 8083
start transaction-service 8084
start fund-transfer-service 8085
start notification-service 8086
start api-gateway 8080
for s in 8081:auth-service 8082:customer-service 8083:account-service 8084:transaction-service 8085:fund-transfer-service 8086:notification-service 8080:api-gateway; do
  wait_for "${s%:*}" "${s#*:}"
done
echo
echo "Backend is up. Give the services about 30 seconds to find each other, then run the frontend:"
echo "  cd ../Frontend && npm install && npm run dev     ->  http://localhost:5173"
echo "Eureka dashboard: http://localhost:8761"
