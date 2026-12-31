FROM registry.redhat.io/ubi9/nodejs-24:latest AS build
WORKDIR /opt/app-root/src
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM registry.redhat.io/ubi9/nginx-126:latest
COPY --from=build /opt/app-root/src/dist /opt/app-root/src
COPY nginx.conf /etc/nginx/nginx.conf
EXPOSE 8080
# Non-root user provided by the Red Hat nginx image
USER 1001
CMD ["nginx", "-g", "daemon off;"]
