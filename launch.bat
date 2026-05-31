@echo off
set JAVA_HOME=C:\Users\Souten\.jdks\ms-17.0.15
set MAVEN_HOME=D:\________________Newsofe\maven\apache-maven-3.9.14
set PATH=%JAVA_HOME%\bin;%MAVEN_HOME%\bin;%PATH%
cd /d E:\making-rubbish\Delivery-Guang-project\springBootBase
echo === 开始编译... ===
call mvn clean compile
if %ERRORLEVEL% neq 0 (
    echo !!! 编译失败 !!!
    pause
    exit /b 1
)
echo === 编译成功，启动 Spring Boot... ===
call mvn spring-boot:run
