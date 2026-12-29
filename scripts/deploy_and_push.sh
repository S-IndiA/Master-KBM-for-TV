#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# Master KBM for TV — Automated Build, ADB Deploy & GitHub Push Script
# ==============================================================================
# Usage:
#   ./scripts/deploy_and_push.sh [options]
#
# Options:
#   --tv-only       Build and deploy to Android TV; skip Git commit & push.
#   --no-push       Alias for skipping Git push (still builds & deploys).
#   --no-launch     Do not launch the Leanback activity after install.
#   --release       Build release APK instead of debug APK.
#   --dry-run       Print actions without running adb install or git push.
#   -m "message"    Custom Git commit message.
#   -h, --help      Show this help message.
#
# Environment variables (can also be placed in a local .env file):
#   TV_IP           Android TV LAN IP address (e.g. 192.168.1.100)
#   ADB_PORT        TCP/IP ADB connect port (default: 5555)
#   ADB_PAIR_PORT   Optional Android 11+ wireless debugging pairing port
#   ADB_PAIR_CODE   Optional Android 11+ wireless debugging pairing code
#   APP_PACKAGE     Package name (default: com.masterkbm.tv)
#   GITHUB_REPO     Repo name (default: "Master KBM for TV")
#   GITHUB_REMOTE   Git remote name (default: origin)
#   GITHUB_BRANCH   Git branch name (default: main)
# ==============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${REPO_ROOT}"

# Load .env if present
if [[ -f ".env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source ".env"
  set +a
fi

TV_IP="${TV_IP:-}"
ADB_PORT="${ADB_PORT:-5555}"
ADB_PAIR_PORT="${ADB_PAIR_PORT:-}"
ADB_PAIR_CODE="${ADB_PAIR_CODE:-}"
APP_PACKAGE="${APP_PACKAGE:-com.masterkbm.tv}"
GITHUB_REPO="${GITHUB_REPO:-Master KBM for TV}"
GITHUB_REMOTE="${GITHUB_REMOTE:-origin}"
GITHUB_BRANCH="${GITHUB_BRANCH:-main}"

SKIP_PUSH=false
NO_LAUNCH=false
BUILD_TYPE="debug"
DRY_RUN=false
COMMIT_MSG="Update Master KBM for TV ($(date -u '+%Y-%m-%d %H:%M UTC'))"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --tv-only|--no-push)
      SKIP_PUSH=true
      shift
      ;;
    --no-launch)
      NO_LAUNCH=true
      shift
      ;;
    --release)
      BUILD_TYPE="release"
      shift
      ;;
    --dry-run)
      DRY_RUN=true
      shift
      ;;
    -m)
      COMMIT_MSG="$2"
      shift 2
      ;;
    -h|--help)
      sed -n '3,26p' "$0"
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

run_cmd() {
  if [[ "${DRY_RUN}" == "true" ]]; then
    echo "[dry-run] $*"
  else
    "$@"
  fi
}

echo "==> Master KBM for TV pipeline"
echo "    Build type : ${BUILD_TYPE}"
echo "    Repo name  : ${GITHUB_REPO}"
echo "    Dry run    : ${DRY_RUN}"
echo "    Skip push  : ${SKIP_PUSH}"

# 1. Build & verify with Gradle
if [[ ! -x "./gradlew" ]]; then
  echo "ERROR: ./gradlew not found or not executable in ${REPO_ROOT}" >&2
  exit 1
fi

echo "==> Running unit tests and lint..."
run_cmd ./gradlew testDebugUnitTest lintDebug

if [[ "${BUILD_TYPE}" == "release" ]]; then
  echo "==> Building release APK..."
  run_cmd ./gradlew assembleRelease
  APK_PATH="app/build/outputs/apk/release/app-release-unsigned.apk"
  if [[ -f "app/build/outputs/apk/release/app-release.apk" ]]; then
    APK_PATH="app/build/outputs/apk/release/app-release.apk"
  fi
else
  echo "==> Building debug APK..."
  run_cmd ./gradlew assembleDebug
  APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
fi

if [[ "${DRY_RUN}" == "false" && ! -f "${APK_PATH}" ]]; then
  echo "ERROR: Expected APK not found at ${APK_PATH}" >&2
  exit 1
fi
echo "==> APK ready: ${APK_PATH}"

# 2. Deploy to Android TV over ADB
if [[ -z "${TV_IP}" ]]; then
  echo "==> TV_IP not set; skipping ADB deploy. (Set TV_IP in .env or env var to deploy.)"
else
  if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: adb not found on PATH." >&2
    exit 1
  fi

  if [[ -n "${ADB_PAIR_PORT}" ]]; then
    echo "==> Pairing with Android TV at ${TV_IP}:${ADB_PAIR_PORT}..."
    if [[ -n "${ADB_PAIR_CODE}" ]]; then
      run_cmd adb pair "${TV_IP}:${ADB_PAIR_PORT}" "${ADB_PAIR_CODE}"
    else
      run_cmd adb pair "${TV_IP}:${ADB_PAIR_PORT}"
    fi
  fi

  echo "==> Connecting to Android TV at ${TV_IP}:${ADB_PORT}..."
  run_cmd adb connect "${TV_IP}:${ADB_PORT}"

  echo "==> Installing ${APK_PATH}..."
  run_cmd adb -s "${TV_IP}:${ADB_PORT}" install -r "${APK_PATH}"

  if [[ "${NO_LAUNCH}" == "false" ]]; then
    echo "==> Launching ${APP_PACKAGE} (LEANBACK_LAUNCHER)..."
    run_cmd adb -s "${TV_IP}:${ADB_PORT}" shell monkey -p "${APP_PACKAGE}" -c android.intent.category.LEANBACK_LAUNCHER 1
  fi
fi

# 3. Git commit & push
if [[ "${SKIP_PUSH}" == "true" ]]; then
  echo "==> Skipping Git push (--tv-only / --no-push)."
  exit 0
fi

if ! command -v git >/dev/null 2>&1; then
  echo "WARN: git not installed or not on PATH; skipping Git commit/push." >&2
  exit 0
fi

if [[ ! -d ".git" ]]; then
  echo "==> Initializing Git repository..."
  run_cmd git init -b "${GITHUB_BRANCH}"
fi

# Ensure clean working tree check
if [[ "${DRY_RUN}" == "false" ]]; then
  STATUS="$(git status --porcelain)"
  if [[ -z "${STATUS}" ]]; then
    echo "==> Working tree is clean; skipping commit and push."
    exit 0
  fi
fi

echo "==> Staging and committing project files..."
run_cmd git add -A
run_cmd git commit -m "${COMMIT_MSG}"

if git remote get-url "${GITHUB_REMOTE}" >/dev/null 2>&1; then
  echo "==> Pushing to ${GITHUB_REMOTE}/${GITHUB_BRANCH}..."
  run_cmd git push -u "${GITHUB_REMOTE}" "${GITHUB_BRANCH}"
else
  echo "WARN: Git remote '${GITHUB_REMOTE}' is not configured yet."
  echo "      Create a GitHub repo named '${GITHUB_REPO}' and run:"
  echo "      git remote add ${GITHUB_REMOTE} https://github.com/<USER>/Master-KBM-for-TV.git"
  echo "      git push -u ${GITHUB_REMOTE} ${GITHUB_BRANCH}"
fi

echo "==> Done."
