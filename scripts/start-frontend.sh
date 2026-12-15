#!/usr/bin/env bash
# Installs dependencies (first run) and starts the Angular dev server on http://localhost:4200
set -e
cd "$(dirname "$0")/../frontend"
[ -d node_modules ] || npm install
npm start
