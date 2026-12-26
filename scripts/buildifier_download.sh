#!/bin/bash

set -e

BUILDIFIER="4.2.5"

platform="$(uname -s)-$(uname -m)"

case "$platform" in
  Darwin-arm64) asset="buildifier-darwin-arm64" ;;
  Darwin-x86_64) asset="buildifier-darwin-amd64" ;;
  Linux-x86_64) asset="buildifier-linux-amd64" ;;
  Linux-aarch64|Linux-arm64) asset="buildifier-linux-arm64" ;;
  *)
    echo "Unsupported platform for Buildifier: $platform" >&2
    exit 1
    ;;
esac

echo "Using Buildifier version $BUILDIFIER ($asset)"

curl -fsSL -o buildifier \
  "https://github.com/bazelbuild/buildtools/releases/download/$BUILDIFIER/$asset"

chmod a+x buildifier

echo "Buildifier downloaded successfully"
