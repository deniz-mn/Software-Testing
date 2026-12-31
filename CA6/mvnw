#!/bin/sh
# Lightweight Maven bootstrap wrapper. Downloads Maven on the first run.
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
MAVEN_VERSION="3.9.9"
MAVEN_DIST="apache-maven-${MAVEN_VERSION}"
MAVEN_HOME="${HOME}/.m2/wrapper/dists/${MAVEN_DIST}"
MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/${MAVEN_DIST}-bin.zip"

if [ ! -x "${MAVEN_HOME}/bin/mvn" ]; then
    CACHE_DIR="${HOME}/.m2/wrapper/dists"
    ZIP_FILE="${CACHE_DIR}/${MAVEN_DIST}-bin.zip"
    mkdir -p "${CACHE_DIR}"
    echo "Downloading Apache Maven ${MAVEN_VERSION}..."
    if command -v curl >/dev/null 2>&1; then
        curl -fL "${MAVEN_URL}" -o "${ZIP_FILE}"
    elif command -v wget >/dev/null 2>&1; then
        wget -O "${ZIP_FILE}" "${MAVEN_URL}"
    else
        echo "Error: curl or wget is required to download Maven." >&2
        exit 1
    fi
    unzip -q -o "${ZIP_FILE}" -d "${CACHE_DIR}"
    rm -f "${ZIP_FILE}"
fi

exec "${MAVEN_HOME}/bin/mvn" -f "${PROJECT_DIR}/pom.xml" "$@"
