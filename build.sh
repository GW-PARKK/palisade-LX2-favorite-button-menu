#!/bin/sh
# 즐겨찾기 메뉴를 빌드해 NEMESIS 설치용 USB 묶음(out/favmenu-usb.zip)을 만든다.
#
# 필요한 환경 변수
#   ANDROID_BUILD_TOOLS  안드로이드 build-tools 폴더
#   TOOLS                android-19.jar가 있는 폴더(기본: .tools)
#   SIGN_KEY, SIGN_CERT  앱 서명에 쓸 RSA 키와 인증서(PEM)
# NEMESIS는 업데이트할 때 앱을 지우고 다시 깔기 때문에 서명키가 매번 달라도 된다.
set -eu

cd "$(dirname "$0")"
root=$PWD
sdk=${ANDROID_BUILD_TOOLS:?build-tools 폴더를 지정하세요}
platform=${TOOLS:-$root/.tools}/android-19.jar
id=$(sed -n 's/^id=//p' package/NEMESIS.data)

need() { [ -f "$1" ] || { echo "파일이 없습니다: $1" >&2; exit 1; }; }
need "$platform"
need "${SIGN_KEY:?서명키를 지정하세요}"
need "${SIGN_CERT:?인증서를 지정하세요}"

work=$root/out/build
rm -rf "$work"
mkdir -p "$work/java" "$work/class" "$work/dex" "$work/stage/app" "$work/usb/packages"
trap 'rm -f "$work/sign.der"' EXIT

compile_app() {
    "$sdk/aapt" package -f -m -I "$platform" -M app/AndroidManifest.xml -S app/res -J "$work/java" -F "$work/app.apk"
    find app/src "$work/java" -name '*.java' > "$work/sources.txt"
    javac -encoding UTF-8 -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$platform" -d "$work/class" @"$work/sources.txt"
    find "$work/class" -name '*.class' -exec "$sdk/d8" --release --min-api 19 --lib "$platform" --output "$work/dex" {} +
    (cd "$work/dex" && "$sdk/aapt" add "$work/app.apk" classes.dex) > /dev/null
}

# 안드로이드 4.4는 v1(JAR) 서명만 읽는다.
sign_app() {
    "$sdk/zipalign" -f 4 "$work/app.apk" "$work/app-aligned.apk"
    (umask 077; openssl pkcs8 -topk8 -nocrypt -in "$SIGN_KEY" -outform DER -out "$work/sign.der")
    "$sdk/apksigner" sign --key "$work/sign.der" --cert "$SIGN_CERT" --min-sdk-version 19 \
        --v1-signing-enabled true --v2-signing-enabled false --v3-signing-enabled false \
        --out "$1" "$work/app-aligned.apk"
    "$sdk/apksigner" verify --min-sdk-version 19 "$1"
}

make_usb() {
    cp package/NEMESIS.data "$work/stage/"
    cp -R package/scripts "$work/stage/"
    chmod 755 "$work"/stage/scripts/*.sh
    (cd "$work/stage" && zip -qrX "$work/usb/packages/$id.zip" NEMESIS.data scripts app)
    printf '%s\n' '[nemesis]' version=1.0 type=install "path=packages/$id.zip" > "$work/usb/NEMESIS.data"
    rm -f out/favmenu-usb.zip
    (cd "$work/usb" && zip -qrX "$root/out/favmenu-usb.zip" NEMESIS.data packages)
    cp "$work/usb/packages/$id.zip" out/
}

echo "1/3 앱 컴파일"; compile_app
echo "2/3 서명";      sign_app "$work/stage/app/favmenu.apk"
echo "3/3 USB 묶음";  make_usb
echo "완료: out/favmenu-usb.zip"
