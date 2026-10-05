# UniManager EE — image applicative (WildFly 37 + EAR).
# Construction (depuis la racine du dépôt) : docker build -f docker/Dockerfile -t unimanager .
# NB : ce Dockerfile n'a pas pu être construit dans l'environnement de développement (pas de démon Docker) ;
# les étapes reproduisent celles de tests/run-e2e.sh, exécutées et validées.

# ---- 1. Construction de l'EAR --------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY gestion-universitaire-ejb/pom.xml gestion-universitaire-ejb/
COPY gestion-universitaire-web/pom.xml gestion-universitaire-web/
COPY gestion-universitaire-ear/pom.xml gestion-universitaire-ear/
RUN mvn -B -q dependency:go-offline -DskipTests || true
COPY . .
RUN mvn -B -q package -DskipTests

# ---- 2. WildFly configuré (datasource, Elytron, JMS, mail) --------------------------------
FROM eclipse-temurin:21-jre AS wildfly
ARG WILDFLY_VERSION=37.0.0.Final
ARG PG_DRIVER_VERSION=42.7.4
RUN apt-get update && apt-get install -y --no-install-recommends curl unzip ca-certificates \
    && rm -rf /var/lib/apt/lists/*
RUN curl -fsSL -o /tmp/wildfly.zip \
        "https://github.com/wildfly/wildfly/releases/download/${WILDFLY_VERSION}/wildfly-${WILDFLY_VERSION}.zip" \
    && unzip -q /tmp/wildfly.zip -d /opt && mv /opt/wildfly-${WILDFLY_VERSION} /opt/wildfly && rm /tmp/wildfly.zip \
    && curl -fsSL -o /tmp/postgresql.jar \
        "https://repo.maven.apache.org/maven2/org/postgresql/postgresql/${PG_DRIVER_VERSION}/postgresql-${PG_DRIVER_VERSION}.jar"
COPY wildfly/setup-wildfly.cli /tmp/setup-wildfly.cli
# Les paramètres sont des expressions ${env.XXX:défaut} : ils sont résolus au démarrage du conteneur.
RUN PG_DRIVER_JAR=/tmp/postgresql.jar /opt/wildfly/bin/jboss-cli.sh --file=/tmp/setup-wildfly.cli > /tmp/cli.log 2>&1 \
    && ! grep -E "failed|Failure" /tmp/cli.log

# ---- 3. Image finale ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home --home-dir /opt/wildfly --shell /usr/sbin/nologin wildfly
COPY --from=wildfly --chown=wildfly:wildfly /opt/wildfly /opt/wildfly
COPY --from=build --chown=wildfly:wildfly /src/gestion-universitaire-ear/target/gestion-universitaire.ear /opt/wildfly/standalone/deployments/
USER wildfly
WORKDIR /opt/wildfly
ENV DB_HOST=postgres DB_PORT=5432 DB_NAME=unimanager DB_USER=unimanager \
    JAVA_OPTS="-Xms256m -Xmx768m -Djava.awt.headless=true"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=6 \
    CMD curl -fsS http://localhost:8080/unimanager/login > /dev/null || exit 1
# Mot de passe de la base : variable DB_PASSWORD ; compte admin initial : -Dunimanager.admin.password=... dans JAVA_OPTS
CMD ["/opt/wildfly/bin/standalone.sh", "-c", "standalone-full.xml", "-b", "0.0.0.0"]
