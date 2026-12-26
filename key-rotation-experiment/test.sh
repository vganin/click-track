#!/bin/bash
set -uo pipefail
API=$1; DIR=$2; PKG=com.example.rotation; MARK=/data/data/$PKG/marker
run() {
  local name=$1; shift; local n=0
  adb uninstall $PKG >/dev/null 2>&1
  for apk in "$@"; do
    n=$((n + 1))
    local out; out=$(adb install --no-incremental -r "$DIR/$apk.apk" 2>&1 | tr -d '\r' | tr '\n' ' ')
    local res; res=$(grep -oE 'INSTALL_[A-Z_]+' <<<"$out" | head -1); [ -z "$res" ] && { grep -q Success <<<"$out" && res=OK || res="?? $out"; }
    [ "$res" = OK ] || echo "DETAIL|$API|$name|$apk|$out"
    [ $n = 1 ] && adb shell "echo kept > $MARK"
    local ver; ver=$(adb shell dumpsys package $PKG | tr -d '\r' | grep -m1 -oE 'versionCode=[0-9]+')
    echo "RESULT|$API|$name|$n|$apk|$res|$ver|data=$(adb shell cat $MARK 2>&1 | tr -d '\r')"
  done
}
adb root; sleep 5; adb wait-for-device
echo "DEVICE|$API|$(adb shell getprop ro.build.version.release | tr -d '\r')|sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')|$(adb shell getprop ro.build.fingerprint | tr -d '\r')|$(adb shell id -u | tr -d '\r')"
run control-same-key       old-v1 old-v2
run no-lineage             old-v1 new-v2
run rotated-default        old-v1 rot33-v2 new-v3
run rotated-from-28        old-v1 rot28-v2 new-v3
run back-to-old-default    old-v1 rot33-v2 old-v3
run back-to-old-from-28    old-v1 rot28-v2 old-v3
run fresh-rotated-default  rot33-v1 new-v2
run fresh-rotated-from-28  rot28-v1 new-v2
run new-then-rot-default   new-v1 rot33-v2
run new-then-rot-from-28   new-v1 rot28-v2

if [ "$API" = 30 ]; then
  for mode in --incremental --no-incremental default; do
    for i in 1 2; do
      adb uninstall $PKG; adb install --no-incremental "$DIR/old-v1.apk"; adb logcat -c
      flag=$mode; [ $mode = default ] && flag=
      echo "PROBE|$mode|$i|$(adb install $flag -r "$DIR/rot28-v2.apk" 2>&1 | tr '\r\n' '  ')|$(adb shell dumpsys package $PKG | grep -m1 versionCode)"
      adb logcat -d | grep -iE 'PackageManager|PackageInstaller|incremental' | tail -15
    done
  done
fi
