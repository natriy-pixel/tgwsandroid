set -eu
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant org.tgws.mobile android.permission.POST_NOTIFICATIONS
adb shell am start -W org.tgws.mobile/.MainActivity
button() {
    adb shell uiautomator dump /sdcard/screen.xml >/dev/null
    adb exec-out cat /sdcard/screen.xml | python -c '
import sys, re, xml.etree.ElementTree as ET
for v in ET.parse(sys.stdin).iter("node"):
    if v.get("text") == sys.argv[1] and v.get("enabled") == "true":
        x,y,a,b = map(int,re.findall(r"\d+",v.get("bounds")))
        print((x+a)//2,(y+b)//2)
        break
else:
    sys.exit(1)' "$1"
}
await_button() {
    for attempt in {1..12}; do
        if coords=$(button "$1"); then echo "$coords"; return 0; fi
        sleep 1
    done
    adb logcat -d -s TGWS:E AndroidRuntime:E python.stderr:E >&2
    return 1
}
for cycle in 1 2; do
    pos=$(await_button Запустить)
    adb shell input tap $pos
    await_button 'Подключить в Telegram'
    adb shell 'echo test | toybox nc -w 2 127.0.0.1 1443' || adb shell 'ss -ltn | grep 127.0.0.1:1443'
    pos=$(await_button Остановить)
    adb shell input tap $pos
    await_button Запустить
done
