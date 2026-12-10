#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

KEYSTORE_FILE="${KEYSTORE_PATH:-$PROJECT_ROOT/my-upload-key.jks}"
if [[ ! -f "$KEYSTORE_FILE" ]]; then
  echo "[LỖI] Không tìm thấy tệp keystore Release tại: $KEYSTORE_FILE"
  echo "Vui lòng đặt biến môi trường KEYSTORE_PATH, STORE_PASSWORD và KEY_PASSWORD (xem DTMINAL_RELEASE.md)."
  exit 1
fi

if [[ -z "${STORE_PASSWORD:-}" || -z "${KEY_PASSWORD:-}" ]]; then
  echo "[LỖI] Thiếu biến môi trường STORE_PASSWORD hoặc KEY_PASSWORD cho cấu hình ký Release."
  exit 1
fi

mkdir -p "$PROJECT_ROOT/build-logs"
LOG_FILE="$PROJECT_ROOT/build-logs/build-bundle-$(date +%Y%m%d-%H%M%S).log"

GRADLE_ARGS=(":app:bundleRelease" "--no-daemon" "--stacktrace")
ARCH="$(uname -m)"
if [[ "$ARCH" == "aarch64" || "$ARCH" == "arm64" ]]; then
  if [[ -n "${AAPT2_ARM64_PATH:-}" && -x "${AAPT2_ARM64_PATH:-}" ]]; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64_PATH")
  elif command -v aapt2 >/dev/null 2>&1; then
    GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$(command -v aapt2)")
  fi
fi

echo "[BẮT ĐẦU] Biên dịch Release AAB..."
echo "Nhật ký build: $LOG_FILE"

if "$PROJECT_ROOT/gradlew" "${GRADLE_ARGS[@]}" 2>&1 | tee "$LOG_FILE"; then
  AAB_PATH="$PROJECT_ROOT/app/build/outputs/bundle/release/app-release.aab"
  if [[ -f "$AAB_PATH" ]]; then
    echo "[THÀNH CÔNG] Đã tạo Release AAB tại: app/build/outputs/bundle/release/app-release.aab"
  else
    echo "[LỖI] Gradle kết thúc nhưng không tìm thấy app/build/outputs/bundle/release/app-release.aab."
    exit 1
  fi
else
  echo "[THẤT BẠI] Biên dịch Release AAB gặp lỗi. Xem nhật ký tại: $LOG_FILE"
  exit 1
fi
