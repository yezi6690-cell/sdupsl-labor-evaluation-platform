# ==============================================================================
# Stage 1: Vue 3 + TypeScript + Vite Production Build
# ==============================================================================
FROM node:20-alpine AS builder
WORKDIR /build

COPY package*.json ./
RUN npm ci

COPY . .
RUN npm run build

# ==============================================================================
# Stage 2: Nginx Web Server & Same-Origin Reverse Proxy (/api + /labor-files)
# ==============================================================================
FROM nginx:1.27-alpine

ENV TZ=Asia/Shanghai

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /build/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
