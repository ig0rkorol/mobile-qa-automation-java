#!/usr/bin/env bash
# One-command local run: ./scripts/run_tests.sh [extra maven args]
#   ./scripts/run_tests.sh -Dcucumber.filter.tags="@smoke"
# Needs: a booted emulator/device (adb devices), JDK 21, Maven, Node.js.
# Produces: target/allure-results, Allure HTML report in target/allure-report.
# Exit code comes from scripts/known_bug_gate.py (known bugs do not fail the run).
set -euo pipefail
cd "$(dirname "$0")/.."

APPIUM_VERSION="${APPIUM_VERSION:-3.5.0}"
UIA2_VERSION="${UIA2_VERSION:-7.6.1}"

if ! command -v appium >/dev/null 2>&1; then
  npm install -g "appium@${APPIUM_VERSION}"
fi
if ! appium driver list --installed 2>&1 | grep -q uiautomator2; then
  appium driver install "uiautomator2@${UIA2_VERSION}"
fi

ADB="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/platform-tools/adb"
command -v "$ADB" >/dev/null 2>&1 || ADB=adb
if ! "$ADB" devices | awk 'NR>1 && $2=="device"' | grep -q .; then
  echo "No device/emulator found. Start one, e.g.: emulator -avd <name>" >&2
  exit 1
fi

# @known-bug scenarios fail on purpose while their bug exists, so Maven's own verdict is ignored
# and the result gate decides (fails only on new failures, crashes/ANRs, or a fixed known bug).
rm -rf target/allure-results artifacts
mvn -B test -Dmaven.test.failure.ignore=true "$@"
mvn -B -q allure:report || true   # categories.json is copied into the results by the build (pom.xml)
echo "Allure report: target/allure-report/ — open it with: mvn allure:serve"
python3 scripts/known_bug_gate.py target/allure-results
