# nginx: /etc/nginx/sites-available/sonora.itstep.click  (sonora.itstep.click)
# HTTPS додає certbot. KAVA слухає лише 127.0.0.1:8080, назовні — тільки через nginx.
server {
server_name   sonora.itstep.click *.sonora.itstep.click;
client_max_body_size 250M;
location / {
        proxy_pass         http://localhost:8080;
        proxy_http_version 1.1;
        proxy_set_header   Upgrade $http_upgrade;
        proxy_set_header   Connection keep-alive;
        proxy_set_header   Host $host;
        proxy_cache_bypass $http_upgrade;
        proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto $scheme;
    }
}

