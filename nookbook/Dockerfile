# Multi-stage Dockerfile for Flutter Web
FROM ghcr.io/cirruslabs/flutter:3.44.0 AS build
WORKDIR /app
ARG FACEBOOK_APP_ID
COPY pubspec.yaml pubspec.lock ./
RUN flutter pub get
COPY . .
RUN flutter build web --release --dart-define=USE_MOCK=false --dart-define=FACEBOOK_APP_ID=$FACEBOOK_APP_ID

FROM nginx:alpine
COPY --from=build /app/build/web /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
