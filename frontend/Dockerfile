# Expects a pre-built dist/ directory produced by the CI build stage.
# The bundle is built by Vite (npm run build) and passed as an artifact.
FROM nginx:1.27-alpine

RUN rm -rf /usr/share/nginx/html/*

COPY dist /usr/share/nginx/html
COPY conf.d/default.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
