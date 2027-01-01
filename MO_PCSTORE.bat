@echo off
cd /d "%~dp0"
echo Lan dau: chay Cai_Dat_PCStore.bat voi quyen Administrator.
echo Mo trinh duyet tai http://pcstore.vn:8080 sau khi ung dung khoi dong.
call mvnw.cmd spring-boot:run
pause
