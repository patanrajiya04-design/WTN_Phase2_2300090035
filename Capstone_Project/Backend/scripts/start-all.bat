@echo off
rem Windows: start MySQL and Kafka first, then double-click this file.
cd /d "%~dp0.."
call mvnw.cmd -q -DskipTests package || exit /b 1
start "eureka-server" java -Xmx256m -jar eureka-server\target\eureka-server-1.0.0.jar
timeout /t 20
for %%s in (auth-service customer-service account-service transaction-service fund-transfer-service notification-service api-gateway) do start "%%s" java -Xmx256m -jar %%s\target\%%s-1.0.0.jar
echo Wait about one minute, then run the frontend.
