@echo off
cd /d E:\making-rubbish\Delivery-Guang-project\springBootBase
echo Starting Spring Boot on port 9090...
mvn spring-boot:run > D:\backend.log 2>&1
echo Spring Boot stopped.
pause
