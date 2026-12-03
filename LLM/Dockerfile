
FROM node:20-alpine

# 1. Installer et compiler Profanity Checker
WORKDIR /app/profanity-checker-fr-main/profanity-checker-fr-main

COPY profanity-checker-fr-main/profanity-checker-fr-main/package*.json ./
RUN npm install

COPY profanity-checker-fr-main/profanity-checker-fr-main/ ./
RUN npm run build

# 2. Installer le service LLM
WORKDIR /app/LLM

COPY LLM/package*.json ./
RUN npm install

COPY LLM/ ./

EXPOSE 3001

CMD ["npx", "tsx", "server.ts"]
