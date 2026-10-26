#!/usr/bin/env bash
# One-command local run: ./scripts/run_tests.sh [extra maven args]
#   ./scripts/run_tests.sh -Dcucumber.filter.tags="@smoke"
# Needs: a booted emulator/device (adb devices), JDK 21, Maven, Node.js.
# Produces: target/allure-results, Allure HTML report in target/site/allure-maven-plugin.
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

status=0
mvn -B test "$@" || status=$?
cp allure/categories.json target/allure-results/ 2>/dev/null || true
mvn -B -q allure:report || true
echo "Allure report: target/site/allure-maven-plugin/index.html"
exit $status
