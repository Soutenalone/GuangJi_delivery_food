@echo off
set JAVA_HOME=C:\Users\Souten\.jdks\ms-17.0.15
set MAVEN_HOME=D:\________________Newsofe\maven\apache-maven-3.9.14
set PATH=%JAVA_HOME%\bin;%MAVEN_HOME%\bin;%PATH%
cd /d E:\making-rubbish\Delivery-Guang-project\springBootBase
echo ===== Compiling... =====
mvn clean compile
echo ===== Starting Spring Boot... =====
mvn spring-boot:run
