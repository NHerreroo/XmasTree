@echo off
REM Arranca el Arbol de Navidad de la clase (doble clic)
cd /d "%~dp0"
echo Arrancando... cuando veas "Started ChristmasTreeApplication" abre http://localhost:8080/tree
call "%~dp0mvnw.cmd" spring-boot:run
pause
