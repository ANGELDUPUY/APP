# Simple Dockerfile for backend
FROM node:18-alpine
WORKDIR /app
COPY backend/package.json ./
RUN npm install --production
COPY backend ./backend
WORKDIR /app/backend
EXPOSE 4000
CMD [ "node", "server.js" ]
