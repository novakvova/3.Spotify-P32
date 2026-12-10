@echo off
setlocal

REM ==== Налаштування ====
set DOCKER_USER=novakvova
set TAG=latest
set VITE_API_URL=https://sonora-api.itstep.click

REM ==== WEB ====
cd /d "%~dp0vite-spotify"
docker build -t %DOCKER_USER%/sonora-app:%TAG% --build-arg VITE_API_URL=%VITE_API_URL% . || goto :error
docker push %DOCKER_USER%/sonora-app:%TAG% || goto :error

REM ==== API ====
cd /d "%~dp0JavaSpringBootSpotify"
docker build -t %DOCKER_USER%/sonora-api:%TAG% . || goto :error
docker push %DOCKER_USER%/sonora-api:%TAG% || goto :error

echo DONE
pause
exit /b 0

:error
echo ERROR: build or push failed
pause
exit /b 1
