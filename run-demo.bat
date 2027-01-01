@echo off
cd /d "%~dp0"
echo Lan dau: chay Cai_Dat_PCStore.bat voi quyen Administrator.
echo Dia chi website: http://pcstore.vn:8080
call mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
pause
