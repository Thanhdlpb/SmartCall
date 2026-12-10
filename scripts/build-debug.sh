#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

mkdir -p "$PROJECT_ROOT/build-logs"
LOG_FILE="$PROJECT_ROOT/build-logs/build-debug-$(date +%Y%m%d-%H%M%S).log"

GRADLE_ARGS=(":app:assembleDebug" "--no-daemon" "--stacktrace")
ARCH="$(uname -m)"
if [[ "$ARCH" == "aarch64" || "$ARCH" == "arm64" ]]; then
  if [[ -n "${AAPT2_ARM64_PATH:-}" && -x "${AAPT2_ARM64_PATH:-}" ]]; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64_PATH")
  elif command -v aapt2 >/dev/null 2>&1; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$(command -v aapt2)")
  fi
fi

echo "[BẮT ĐẦU] Biên dịch Debug APK..."
echo "Nhật ký build: $LOG_FILE"

if "$PROJECT_ROOT/gradlew" "${GRADLE_ARGS[@]}" 2>&1 | tee "$LOG_FILE"; then
  APK_PATH="$PROJECT_ROOT/app/build/outputs/apk/debug/app-debug.apk"
  if [[ -f "$APK_PATH" ]]; then
    echo "[THÀNH CÔNG] Đã tạo Debug APK tại: app/build/outputs/apk/debug/app-debug.apk"
  else
    echo "[LỖI] Gradle kết thúc nhưng không tìm thấy tệp Debug APK."
    exit 1
  fi
else
  echo "[THẤT BẠI] Biên dịch Debug APK gặp lỗi. Xem nhật ký tại: $LOG_FILE"
  exit 1
fi
