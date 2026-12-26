# The web interface is static files (HTML, CSS, JavaScript) served by nginx.
# Users open it through the API Gateway: http://localhost:8080
# --chmod=644 makes the files readable by nginx whatever their permissions on the computer.
FROM nginx:1.27-alpine
COPY --chmod=644 index.html app.css icons.js app.js /usr/share/nginx/html/
EXPOSE 80
