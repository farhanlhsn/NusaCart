FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Kosongkan agar frontend memanggil API di origin yang sama (nginx meneruskan /api dan /uploads ke backend).
ARG VITE_API_BASE_URL=
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
# Kontak resmi (opsional); saluran kosong tidak ditampilkan.
ARG VITE_CONTACT_EMAIL=
ARG VITE_CONTACT_WHATSAPP=
ARG VITE_CONTACT_PHONE_DISPLAY=
ARG VITE_CONTACT_ADDRESS=
ENV VITE_CONTACT_EMAIL=$VITE_CONTACT_EMAIL \
    VITE_CONTACT_WHATSAPP=$VITE_CONTACT_WHATSAPP \
    VITE_CONTACT_PHONE_DISPLAY=$VITE_CONTACT_PHONE_DISPLAY \
    VITE_CONTACT_ADDRESS=$VITE_CONTACT_ADDRESS
RUN npm run build

FROM nginxinc/nginx-unprivileged:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
