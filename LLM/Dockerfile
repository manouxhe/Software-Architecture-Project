FROM node:20-alpine

# 1. Installer et compiler Profanity Checker
WORKDIR /app/profanity-checker-fr-main/profanity-checker-fr-main

COPY profanity-checker-fr-main/profanity-checker-fr-main/ ./
RUN npm install
RUN npm run build

# 2. Copier le service LLM
WORKDIR /app/LLM

COPY LLM/ ./
RUN npm install

EXPOSE 3001

CMD ["npx", "tsx", "server.ts"]