#!/usr/bin/env bash
# CI/manual only. The application never runs this checker or makes network requests.
set -euo pipefail
cd "$(dirname "$0")/.."
python3 scripts/check_resource_links.py "$@"
