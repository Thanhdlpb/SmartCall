#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

mkdir -p "$PROJECT_ROOT/build-logs"
LOG_FILE="$PROJECT_ROOT/build-logs/run-tests-$(date +%Y%m%d-%H%M%S).log"

GRADLE_ARGS=(":app:testDebugUnitTest" "--no-daemon" "--stacktrace")
ARCH="$(uname -m)"
if [[ "$ARCH" == "aarch64" || "$ARCH" == "arm64" ]]; then
  if [[ -n "${AAPT2_ARM64_PATH:-}" && -x "${AAPT2_ARM64_PATH:-}" ]]; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64_PATH")
  elif command -v aapt2 >/dev/null 2>&1; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$(command -v aapt2)")
  fi
fi

echo "[BẮT ĐẦU] Chạy toàn bộ 18 kiểm thử đơn vị và Robolectric..."
echo "Nhật ký kiểm thử: $LOG_FILE"

if "$PROJECT_ROOT/gradlew" "${GRADLE_ARGS[@]}" 2>&1 | tee "$LOG_FILE"; then
  echo "[THÀNH CÔNG] Toàn bộ kiểm thử đã vượt qua. Báo cáo HTML: app/build/reports/tests/testDebugUnitTest/index.html"
else
  echo "[THẤT BẠI] Có kiểm thử thất bại. Xem chi tiết tại: $LOG_FILE"
  exit 1
fi
