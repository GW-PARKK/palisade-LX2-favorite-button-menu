#!/bin/sh
# 즐겨찾기 메뉴 NEMESIS 패키지 빌드.
# GitHub Actions: ANDROID_BUILD_TOOLS(aapt,d8,zipalign,apksigner) + TOOLS/android-19.jar,
#   SIGN_KEY(RSA PEM)·SIGN_CERT(cert PEM) 가 주어짐 (워크플로가 자동 생성).
# 결과: out/favmenu-usb.zip  (압축 풀어 FAT32 USB 루트에 복사 → NEMESIS 설치)
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
TOOLS=${TOOLS:-$HERE/.tools}
AJAR=$TOOLS/android-19.jar
BT=${ANDROID_BUILD_TOOLS:-}
AAPT=${AAPT:-$BT/aapt}
SIGN_KEY=${SIGN_KEY:-$HERE/sign/release-key.pem}
SIGN_CERT=${SIGN_CERT:-$HERE/sign/release-cert.pem}
[ -f "$SIGN_KEY" ] || { echo "서명 키 없음: SIGN_KEY=$SIGN_KEY"; exit 1; }
[ -f "$SIGN_CERT" ] || { echo "서명 인증서 없음: SIGN_CERT=$SIGN_CERT"; exit 1; }
OUT=$HERE/out; B=$OUT/build
rm -rf "$B"; mkdir -p "$B/app/classes" "$B/app/gen" "$B/pkg/app" "$B/usb/packages"
JAVAC="javac -nowarn -encoding UTF-8 -source 8 -target 8 -Xlint:-options"

dex() { # dex <out.dex> <classes dir>
  d=$(mktemp -d); "$BT/d8" --min-api 19 --release --lib "$AJAR" --output "$d" $(find "$2" -name '*.class'); cp "$d/classes.dex" "$1"
}

echo "== 앱 빌드 (favmenu.apk)"
"$AAPT" package -f -m -J "$B/app/gen" -M "$HERE/app/AndroidManifest.xml" -S "$HERE/app/res" -I "$AJAR" -F "$B/app/unsigned.apk"
$JAVAC -bootclasspath "$AJAR" -d "$B/app/classes" $(find "$HERE/app/src" "$B/app/gen" -name '*.java')
dex "$B/app/classes.dex" "$B/app/classes"
(cd "$B/app" && "$AAPT" add unsigned.apk classes.dex >/dev/null)

echo "== 서명 (v1, Android 4.4)"
openssl pkcs8 -topk8 -nocrypt -inform PEM -outform DER -in "$SIGN_KEY" -out "$B/app/key.pk8"
"$BT/zipalign" -f 4 "$B/app/unsigned.apk" "$B/app/aligned.apk"
"$BT/apksigner" sign --min-sdk-version 19 --v1-signing-enabled true --v2-signing-enabled false --v3-signing-enabled false \
  --key "$B/app/key.pk8" --cert "$SIGN_CERT" --out "$B/pkg/app/favmenu.apk" "$B/app/aligned.apk"
"$BT/apksigner" verify --min-sdk-version 19 "$B/pkg/app/favmenu.apk"
rm -f "$B/app/key.pk8"

echo "== NEMESIS 패키지 조립"
cp "$HERE/package/NEMESIS.data" "$B/pkg/"
cp -r "$HERE/package/scripts" "$B/pkg/"
cp -r "$HERE/hmgapi-shortcut/nemesis/mod" "$B/pkg/"        # 서명된 HMG-API ★ 바로가기 모드
chmod 755 "$B/pkg/scripts/"*.sh
(cd "$B/pkg" && zip -q -r -X ../usb/packages/com.ccnc.favmenu.zip NEMESIS.data scripts app mod)
cat > "$B/usb/NEMESIS.data" <<EOF
[nemesis]
version=1.0
type=install
path=packages/com.ccnc.favmenu.zip
EOF
rm -f "$OUT/favmenu-usb.zip"
(cd "$B/usb" && zip -q -r -X "$OUT/favmenu-usb.zip" NEMESIS.data packages)
cp "$B/usb/packages/com.ccnc.favmenu.zip" "$OUT/com.ccnc.favmenu.zip"
ls -l "$OUT/favmenu-usb.zip"
echo "빌드 완료: out/favmenu-usb.zip (USB 루트에 압축 해제)"
