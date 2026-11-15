@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0.."
if "%MYSQL_USER%"=="" set /p MYSQL_USER=MySQL 用户名（默认 root）:
if "%MYSQL_USER%"=="" set "MYSQL_USER=root"
echo.
echo 即将重建 cms_db 的 8 张表并写入演示数据。
echo 如果库中已有重要数据，请先备份。
echo.
mysql -u%MYSQL_USER% -p --default-character-set=utf8mb4 < "sql\cms_init.sql"
if errorlevel 1 (
    echo.
    echo 数据库初始化失败，请检查 MySQL 服务、用户名和密码。
    pause
    exit /b 1
)
echo.
echo 数据库初始化完成。
pause
