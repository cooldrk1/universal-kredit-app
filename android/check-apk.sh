#!/usr/bin/env bash
# Ставит APK в эмулятор и проверяет оба экрана: клиента и сотрудника.
set -euo pipefail
adb install -r dist/UniversalKredit-1.1.0.apk
adb shell am start -W -n kg.ucredit.mobile/.MainActivity
wait_text() {
  for _ in $(seq 1 30); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb exec-out cat /sdcard/ui.xml > ui.xml || true
    if grep -q "$1" ui.xml; then echo "found: $1"; return; fi
    sleep 3
  done
  echo "not found: $1"; adb logcat -d | grep -iE "AndroidRuntime|chromium" | tail -30; exit 1
}
wait_text "Сумма кредита"
wait_text "Учебное демо"
xy=$(python3 - <<'P'
import re
n = next(x for x in re.findall(r'<node [^>]*>', open('ui.xml', encoding='utf-8').read()) if 'Кабинет сотрудника' in x)
a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
print((a + c) // 2, (b + d) // 2)
P
)
adb shell input tap $xy
wait_text "Заявки (0)"
adb shell input keyevent 4
wait_text "Сумма кредита"
