#!/bin/sh
set -eu

if [ ! -x "${JAVA_HOME:-}/bin/java" ]; then
  JAVA_BIN="$(command -v java || true)"
  if [ -z "$JAVA_BIN" ]; then
    echo "Java is not available in the container PATH." >&2
    exit 1
  fi
  JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JAVA_BIN")")")"
  export JAVA_HOME
fi

APP_PORT="${PORT:-80}"
sed -i "s/port=\"8080\"/port=\"${APP_PORT}\"/" "$CATALINA_HOME/conf/server.xml"
exec "$CATALINA_HOME/bin/catalina.sh" run
