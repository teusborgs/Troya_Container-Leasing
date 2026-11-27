# =========================================================================
# TROYA — imagem Docker para o Render
# Etapa 1 compila com o Maven Wrapper; etapa 2 executa somente o JAR.
# As credenciais do banco NÃO ficam aqui: vêm das variáveis de ambiente
# DB_URL, DB_USERNAME e DB_PASSWORD configuradas no Render.
# =========================================================================

# ---------- Etapa 1: compilação (Java 17 + Maven Wrapper) ----------
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src ./src

# Gera target/troya.jar (nome definido em <finalName> no pom.xml).
# Os testes rodam no build e não precisam de banco de dados.
RUN chmod +x mvnw && ./mvnw -B package

# ---------- Etapa 2: execução ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/troya.jar troya.jar

# O Render informa a porta na variável PORT (lida pelo application.yaml).
EXPOSE 8080

CMD ["java", "-jar", "troya.jar"]
