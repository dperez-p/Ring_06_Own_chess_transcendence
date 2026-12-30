# Build context is the repository root (see docker-compose.yml).

# Stage 1: build the Angular app into static files.
FROM node:22-alpine AS build
WORKDIR /app
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
RUN npx ng build --configuration production

# Stage 2: nginx serves the static files, terminates HTTPS and proxies the API.
FROM nginx:alpine
RUN apk add --no-cache openssl
# Self-signed certificate for development. Browsers will show a warning once.
RUN mkdir -p /etc/nginx/certs \
    && openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
       -keyout /etc/nginx/certs/selfsigned.key \
       -out /etc/nginx/certs/selfsigned.crt \
       -subj "/CN=localhost"
COPY nginx/nginx.conf /etc/nginx/conf.d/default.conf
# Angular 19 outputs to dist/<project>/browser
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
