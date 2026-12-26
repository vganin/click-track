#!/bin/bash
set -euo pipefail
SDK=$1; OUT=$2; HERE=$(cd "$(dirname "$0")" && pwd)
BT=$SDK/build-tools/37.0.0; JAR=$SDK/platforms/android-37.0/android.jar
mkdir -p "$OUT"; cd "$OUT"
for k in old new; do
  keytool -genkeypair -keystore $k.jks -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=$k"
done
OLD=(--ks old.jks --ks-key-alias k --ks-pass pass:android)
NEW=(--ks new.jks --ks-key-alias k --ks-pass pass:android)
$BT/apksigner rotate --out lineage --old-signer "${OLD[@]}" --new-signer "${NEW[@]}"
for v in 1 2 3; do
  $BT/aapt2 link --manifest "$HERE/AndroidManifest.xml" -I "$JAR" --version-code $v --version-name $v -o raw.apk
  $BT/zipalign -f 4 raw.apk unsigned.apk
  $BT/apksigner sign "${OLD[@]}" --out old-v$v.apk unsigned.apk
  $BT/apksigner sign "${NEW[@]}" --out new-v$v.apk unsigned.apk
  $BT/apksigner sign "${OLD[@]}" --next-signer "${NEW[@]}" --lineage lineage --out rot33-v$v.apk unsigned.apk
  $BT/apksigner sign "${OLD[@]}" --next-signer "${NEW[@]}" --lineage lineage --rotation-min-sdk-version 28 --out rot28-v$v.apk unsigned.apk
done
for a in old new rot33 rot28; do echo "== $a"; $BT/apksigner verify --print-certs -v $a-v1.apk | grep -E 'Verified using|SHA-256|DN'; done
