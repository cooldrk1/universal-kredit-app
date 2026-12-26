#!/usr/bin/env bash
# Ставит APK в эмулятор и проверяет, что приложение открывается и в нём нет кабинета.
set -euo pipefail
adb install -r dist/UniversalKredit3-3.0.0.apk
# Вместо ноутбука отвечает сам эмулятор: проверяем настоящий поиск по UDP
adb shell 'while true; do (echo -n "UK-HERE 8085 test-id Laptop"; sleep 4) | timeout 8 nc -u -l -p 8084 >/dev/null 2>&1; done' >/dev/null 2>&1 &
trap 'kill %1 2>/dev/null || true' EXIT
adb shell am start -W -n kg.ucredit.v3/kg.ucredit.mobile.MainActivity
wait_text() {
  for _ in $(seq 1 30); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb exec-out cat /sdcard/ui.xml > ui.xml || true
    if grep -q "$1" ui.xml; then echo "found: $1"; return; fi
    sleep 3
  done
  echo "not found: $1"; adb logcat -d | grep -iE "AndroidRuntime|chromium" | tail -30; exit 1
}
wait_text "Найден ноутбук «Laptop»"
adb shell input keyevent 4
wait_text "Учебное демо"
wait_text "Получить код"
if grep -q "Кабинет сотрудника" ui.xml; then echo "staff link in the client app"; exit 1; fi
if unzip -l dist/UniversalKredit3-3.0.0.apk | grep -i staff; then echo "staff files in the APK"; exit 1; fi
