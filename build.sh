#!/usr/bin/env bash
# 纯命令行构建 APK（不依赖 Gradle / Android Studio）
# 依赖：JDK 11+、Android SDK build-tools + platform android-34
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
PLATFORM="${PLATFORM_JAR:-$SDK/platforms/android-34/android.jar}"

if [ -z "${JAVA_HOME:-}" ]; then
  for c in /opt/homebrew/opt/openjdk@21 /opt/homebrew/opt/openjdk /usr/libexec/java_home; do
    if [ -x "$c/bin/javac" ]; then JAVA_HOME="$c"; break; fi
  done
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

SRC="$ROOT/app/src/main"
OUT="$ROOT/build"
APP_NAME="yxt"
VER_CODE="4"
VER_NAME="1.0.3"
KEYSTORE="$ROOT/keystore/yxt.jks"
KS_PASS="yxtclock"
KEY_ALIAS="yxt"

[ -x "$BT/aapt2" ] || { echo "找不到 aapt2：$BT"; exit 1; }
[ -f "$PLATFORM" ] || { echo "找不到 android.jar：$PLATFORM"; exit 1; }
command -v javac >/dev/null || { echo "找不到 javac"; exit 1; }

echo "==> 清理"
rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/apk"

echo "==> 编译资源"
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/res.zip"

echo "==> 链接资源 + 生成 R.java"
"$BT/aapt2" link \
  -o "$OUT/apk/base.apk" \
  -I "$PLATFORM" \
  --manifest "$SRC/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version 21 \
  --target-sdk-version 33 \
  --version-code "$VER_CODE" \
  --version-name "$VER_NAME" \
  -A "$SRC/assets" \
  "$OUT/res.zip"

echo "==> 编译 Java"
find "$SRC/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
if ! javac -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$PLATFORM" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt" > "$OUT/javac.log" 2>&1; then
  echo "!! javac 编译失败："
  sed -n '1,40p' "$OUT/javac.log"
  exit 1
fi

echo "==> dex"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --release --min-api 21 --lib "$PLATFORM" --output "$OUT/dex" @"$OUT/classes.txt"

echo "==> 打包"
cp "$OUT/apk/base.apk" "$OUT/apk/unsigned.apk"
( cd "$OUT/dex" && zip -q -X "$OUT/apk/unsigned.apk" classes.dex )

echo "==> 对齐"
"$BT/zipalign" -f -p 4 "$OUT/apk/unsigned.apk" "$OUT/apk/aligned.apk"

echo "==> 签名"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 36500 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=YXT Clock, OU=YXT, O=YXT, L=Beijing, ST=Beijing, C=CN" >/dev/null 2>&1
  echo "    已生成新签名证书 keystore/yxt.jks"
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$ROOT/$APP_NAME.apk" "$OUT/apk/aligned.apk"

"$BT/apksigner" verify --print-certs "$ROOT/$APP_NAME.apk"
echo
echo "==> 完成：$ROOT/$APP_NAME.apk"
ls -lh "$ROOT/$APP_NAME.apk"
