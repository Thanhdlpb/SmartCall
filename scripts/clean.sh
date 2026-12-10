#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

echo "[BẮT ĐẦU] Dọn dẹp thư mục build tạm thời..."
"$PROJECT_ROOT/gradlew" clean --no-daemon
rm -rf "$PROJECT_ROOT/build-logs"
echo "[THÀNH CÔNG] Đã dọn dẹp dữ liệu build tạm thời."
