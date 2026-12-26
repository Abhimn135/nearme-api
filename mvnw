#!/bin/sh
# Lightweight Maven launcher so `nearme-api` builds in Docker / Unix without a global Maven install.
set -eu

MVN_VERSION="3.9.9"
MVN_HOME="${HOME}/.m2/wrapper/apache-maven-${MVN_VERSION}"
MVN_BIN="${MVN_HOME}/bin/mvn"

if [ ! -x "${MVN_BIN}" ]; then
  if command -v mvn >/dev/null 2>&1; then
    exec mvn "$@"
  fi
  echo "Downloading Apache Maven ${MVN_VERSION} to ${MVN_HOME}..."
  mkdir -p "${HOME}/.m2/wrapper"
  ARCHIVE="/tmp/apache-maven-${MVN_VERSION}-bin.tar.gz"
  URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MVN_VERSION}/apache-maven-${MVN_VERSION}-bin.tar.gz"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "${URL}" -o "${ARCHIVE}"
  elif command -v wget >/dev/null 2>&1; then
    wget -qO "${ARCHIVE}" "${URL}"
  else
    echo "Error: curl or wget is required to download Maven ${MVN_VERSION}." >&2
    exit 1
  fi
  tar -xzf "${ARCHIVE}" -C "${HOME}/.m2/wrapper"
  rm -f "${ARCHIVE}"
fi

exec "${MVN_BIN}" "$@"
