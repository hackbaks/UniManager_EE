#!/usr/bin/env bash
# Exécute le scénario de bout en bout contre un WildFly 37 jetable.
#
# Prérequis : JDK 17+, Maven, python3, curl, unzip, et une base PostgreSQL VIDE accessible
#   (DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD ; défaut localhost:5432 unimanager/unimanager).
# Le script construit l'EAR, télécharge WildFly et le driver JDBC (dans $WORKDIR), applique
# wildfly/setup-wildfly.cli, démarre un SMTP de capture, déploie, lance tests/e2e_smoke.py puis arrête tout.
#
#   tests/run-e2e.sh            # code de sortie 0 si toutes les vérifications passent
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORKDIR="${WORKDIR:-$ROOT/target/e2e}"
WILDFLY_VERSION="${WILDFLY_VERSION:-37.0.0.Final}"
WILDFLY_URL="${WILDFLY_URL:-https://github.com/wildfly/wildfly/releases/download/${WILDFLY_VERSION}/wildfly-${WILDFLY_VERSION}.zip}"
PG_DRIVER_URL="${PG_DRIVER_URL:-https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar}"
export DB_HOST="${DB_HOST:-localhost}" DB_PORT="${DB_PORT:-5432}" DB_NAME="${DB_NAME:-unimanager}"
export DB_USER="${DB_USER:-unimanager}" DB_PASSWORD="${DB_PASSWORD:-unimanager}"
export SMTP_HOST="${SMTP_HOST:-127.0.0.1}" SMTP_PORT="${SMTP_PORT:-2525}" HBM2DDL="${HBM2DDL:-update}"
W="$WORKDIR/wildfly-${WILDFLY_VERSION}"
SINK_PID=""

cleanup() {
  [ -x "$W/bin/jboss-cli.sh" ] && "$W/bin/jboss-cli.sh" --connect --command=shutdown >/dev/null 2>&1
  [ -n "$SINK_PID" ] && kill "$SINK_PID" 2>/dev/null
}
trap cleanup EXIT

echo "== 1/5 Construction de l'EAR"
(cd "$ROOT" && mvn -B -q package -DskipTests) || { echo "Échec du build Maven"; exit 2; }
EAR="$ROOT/gestion-universitaire-ear/target/gestion-universitaire.ear"

echo "== 2/5 WildFly ${WILDFLY_VERSION} (configuration via wildfly/setup-wildfly.cli)"
mkdir -p "$WORKDIR"
if [ ! -d "$W" ]; then
  [ -f "$WORKDIR/wildfly.zip" ] || curl -fsSL -o "$WORKDIR/wildfly.zip" "$WILDFLY_URL" || { echo "Téléchargement de WildFly impossible"; exit 2; }
  unzip -q -o "$WORKDIR/wildfly.zip" -d "$WORKDIR"
  [ -f "$WORKDIR/postgresql.jar" ] || curl -fsSL -o "$WORKDIR/postgresql.jar" "$PG_DRIVER_URL" || { echo "Téléchargement du driver impossible"; exit 2; }
  PG_DRIVER_JAR="$WORKDIR/postgresql.jar" "$W/bin/jboss-cli.sh" --file="$ROOT/wildfly/setup-wildfly.cli" >"$WORKDIR/cli.log" 2>&1
  if grep -qE "failed|Failure" "$WORKDIR/cli.log"; then echo "Échec du script CLI :"; grep -E "failed|Failure" "$WORKDIR/cli.log"; exit 2; fi
fi

echo "== 3/5 SMTP de capture (port ${SMTP_PORT}) et démarrage de WildFly"
rm -rf "$WORKDIR/mails"; mkdir -p "$WORKDIR/mails"
OUT="$WORKDIR/mails" python3 "$ROOT/tests/smtp_sink.py" >"$WORKDIR/smtp.log" 2>&1 &
SINK_PID=$!
rm -rf "$W/standalone/deployments/gestion-universitaire.ear"* "$W/standalone/data" "$W/standalone/log"
cp "$EAR" "$W/standalone/deployments/"
JAVA_OPTS="-Xmx768m -Djava.awt.headless=true" nohup "$W/bin/standalone.sh" -c standalone-full.xml >"$WORKDIR/wildfly.log" 2>&1 &
for _ in $(seq 1 90); do
  sleep 2
  [ -f "$W/standalone/deployments/gestion-universitaire.ear.deployed" ] && break
  if [ -f "$W/standalone/deployments/gestion-universitaire.ear.failed" ]; then
    echo "Déploiement en échec — extrait du journal :"; sed 's/\x1b\[[0-9;]*m//g' "$WORKDIR/wildfly.log" | grep -E "ERROR|Caused by" | head -10; exit 3
  fi
done
[ -f "$W/standalone/deployments/gestion-universitaire.ear.deployed" ] || { echo "Délai dépassé au déploiement"; exit 3; }

echo "== 4/5 Scénario de bout en bout"
BASE_URL="${BASE_URL:-http://localhost:8080/unimanager}" MAIL_DIR="$WORKDIR/mails" python3 "$ROOT/tests/e2e_smoke.py" | tee "$WORKDIR/e2e.out"
CODE=${PIPESTATUS[0]}

echo "== 5/5 Terminé (code $CODE) — journaux dans $WORKDIR"
exit "$CODE"
