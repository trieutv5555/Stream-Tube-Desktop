#!/usr/bin/env bash
# Installs the APK on an Android 6.0 emulator, opens the main screens and a video, and fails on a crash.
set -euo pipefail
apk="$1"
pkg=com.streamtube.app.android6lite
mkdir -p smoke
# avdmanager and the emulator look in different places by default on GitHub's runners.
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
avd="$(find "$ANDROID_HOME/cmdline-tools" -name avdmanager | sort -V | tail -n1)"
echo no | "$avd" create avd -n a6 -k "system-images;android-23;google_apis;x86_64" --device "Nexus 5" --force
"$ANDROID_HOME/emulator/emulator" -avd a6 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 > smoke/emulator.txt 2>&1 &
# Small copies of the screenshots go in the log, for when the artifact can't be downloaded.
finish() {
  adb emu kill || true
  command -v convert > /dev/null || sudo apt-get install -y -qq imagemagick > /dev/null 2>&1 || true
  for f in smoke/*.png; do echo "IMG $(basename "$f" .png) $(convert "$f" -resize 640x640 -quality 45 jpg:- | base64 -w0)"; done || true
}
trap finish EXIT
timeout 180 adb wait-for-device || { cat smoke/emulator.txt; echo "::error::The emulator did not start"; exit 1; }
for _ in $(seq 150); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2; done
sleep 45
ls -l "$apk"
echo "Android $(adb shell getprop ro.build.version.release)"
adb install -r "$apk" | tee smoke/install.txt
grep -q Success smoke/install.txt
adb logcat -c || true

# Saves a screenshot and prints the words on screen and the playback state to the log.
shot() {
  adb shell screencap -p /sdcard/s.png && adb pull /sdcard/s.png "smoke/$1.png" > /dev/null
  echo "--- $1"
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || true
  adb pull /sdcard/ui.xml "smoke/$1.xml" > /dev/null 2>&1 || true
  grep -oE '(text|content-desc)="[^"]+"' "smoke/$1.xml" | cut -d'"' -f2 | head -40 | paste -sd'|' - || true
  adb shell dumpsys media_session | grep -E "state=PlaybackState|description=" | head -4 || true
}
# The lines that explain a crash of the app or of Android itself.
why() {
  grep -nE "FATAL|Fatal signal|WATCHDOG|Watchdog|SystemServer|Abort message|backtrace|#[0-9]+ pc|$pkg|AndroidRuntime|has died|Exit zygote|Shutting down VM" smoke/logcat.txt | grep -vE "RuntimeInit uid 0|CheckJNI|Calling main" | cut -c1-300 | head -90
}
check() {
  adb logcat -d -v time > smoke/logcat.txt
  if grep -A40 "FATAL EXCEPTION" smoke/logcat.txt | grep -q "$pkg"; then
    grep -A60 "FATAL EXCEPTION" smoke/logcat.txt; echo "::error::The app crashed ($1)"; exit 1
  fi
  adb shell ps | grep -q "$pkg" || { why; echo "::error::The app is not running ($1)"; exit 1; }
}
adb shell input keyevent 82
adb shell am start -W -n "$pkg/com.streamtube.app.MainActivity"
sleep 30; shot 1-home; check home
adb shell am start -W -a android.intent.action.VIEW -d "https://www.youtube.com/watch?v=jNQXAC9IVRw" "$pkg"
sleep 15; shot 2-video; sleep 15; shot 3-video-later; check video
adb shell dumpsys media_session > smoke/media_session.txt
adb shell input keyevent 3; sleep 8; check background
adb shell dumpsys notification > smoke/notification.txt
adb shell am start -W -n "$pkg/com.streamtube.app.MainActivity"
sleep 5; shot 4-back; check resume
adb shell input keyevent 4; sleep 3; shot 5-mini; check mini
# Car screens, landscape: 1280x720, then 1024x600 with large text (683x400 dp).
car() {
  adb shell wm size "$2"; adb shell wm density "$3"; sleep 8; check "$1-resize"
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/com.streamtube.app.MainActivity" | grep TotalTime
  sleep 25; shot "$1-home"; check "$1-home"
  adb shell am start -W -a android.intent.action.VIEW -d "https://www.youtube.com/watch?v=jNQXAC9IVRw" "$pkg" > /dev/null
  sleep 15; shot "$1-video"; check "$1-video"
}
car 6-car720 1280x720 160
car 7-car600 1024x600 240
adb shell dumpsys meminfo "$pkg" | grep -E "TOTAL|Native Heap|Dalvik Heap" | head -4 || true
echo "--- app warnings"
grep -iE "NoClassDefFound|NoSuchMethod|SSLHandshake|CertPath|LegacyTrust|ExoPlaybackException|PlaybackException|VerifyError|UnknownHost" smoke/logcat.txt | sort | uniq -c | sort -rn | cut -c1-260 | head -40 || true
echo "No crash on Android 6.0"
