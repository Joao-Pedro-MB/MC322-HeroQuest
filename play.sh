#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR_PATH="${SCRIPT_DIR}/target/heroquest.jar"

if [[ ! -f "${JAR_PATH}" ]]; then
    echo "Building HeroQuest CLI..."
    mvn -f "${SCRIPT_DIR}/pom.xml" -q -DskipTests package
fi

exec java -jar "${JAR_PATH}" "$@"
