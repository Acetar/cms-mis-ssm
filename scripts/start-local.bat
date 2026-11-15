@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0.."

if "%TOMCAT_HOME%"=="" (
    echo 请先设置 TOMCAT_HOME，例如：
    echo   set TOMCAT_HOME=D:\path\to\apache-tomcat-9.0.123
    pause
    exit /b 1
)
set "CATALINA_HOME=%TOMCAT_HOME%"
set "CATALINA_BASE=%TOMCAT_HOME%"

if not exist "%TOMCAT_HOME%\bin\catalina.bat" (
    echo 未找到 Tomcat 9：%TOMCAT_HOME%
    pause
    exit /b 1
)

if not exist "target\cms-mis.war" (
    echo 未找到 target\cms-mis.war，请先执行：mvn clean package
    pause
    exit /b 1
)

if "%DB_USERNAME%"=="" set /p DB_USERNAME=MySQL 用户名（默认 root）:
if "%DB_USERNAME%"=="" set "DB_USERNAME=root"
if "%DB_PASSWORD%"=="" set /p DB_PASSWORD=MySQL 密码:

echo.
echo 部署 WAR 到 %TOMCAT_HOME%\webapps
copy /Y "target\cms-mis.war" "%TOMCAT_HOME%\webapps\cms-mis.war" >nul
echo 启动 Tomcat 9 ...
echo 访问地址：http://localhost:8080/cms-mis/login.html
echo.
call "%TOMCAT_HOME%\bin\catalina.bat" run
