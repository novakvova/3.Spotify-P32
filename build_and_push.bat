@echo off

REM ==== WEB ====
cd vite-spotify
docker build -t test-app --build-arg VITE_API_URL=https://test-api.itstep.click .
docker tag test-app:latest novakvova/test-app:latest
docker push novakvova/test-app:latest

REM ==== API ====
cd ..\JavaSpringBootSpotify
docker build -t test-api .
docker tag test-api:latest novakvova/test-api:latest
docker push novakvova/test-api:latest

echo DONE
pause
