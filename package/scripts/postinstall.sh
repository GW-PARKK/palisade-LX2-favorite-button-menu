#!/system/bin/sh
# 설치 직후: HMG-API 가 있으면 ★ 버튼/순정 메뉴 바로가기 모드를 설치·적용.
toast() {
  [ "$(getprop sys.boot_completed)" = 1 ] || return 0
  am broadcast -a com.hkmc.intent.action.TOAST -e com.hkmc.intent.extra.TOAST_MESSAGE "$1" \
    --ez com.hkmc.intent.extra.TOAST_POPUPSHOWING true >/dev/null 2>&1
}
msg="즐겨찾기 메뉴 설치됨"
H=${ROOT:-}/system/bin/hmgapid
if [ -x "$H" ] && [ -f mod/id ] && [ -f mod/package.zip ]; then
  "$H" ping >/dev/null 2>&1 || "$H" daemon >/dev/null 2>&1
  if (umask 077; "$H" engine install "$PWD/mod/package.zip" --from-nemesis); then
    if r=$("$H" engine apply 2>&1); then echo "$r"
      case $r in *"restart the head unit"*) msg="$msg, ★ 바로가기는 재시작 후 메뉴에 나옵니다" ;;
                 *) msg="$msg, 순정 메뉴에 '즐겨찾기 메뉴' 추가 (HMG-API 버튼 설정에서 ★에 지정)" ;; esac
    else echo "$r"; msg="$msg (바로가기는 HMG-API 앱에서 변경 적용 필요)"; fi
  else echo "HMG-API가 바로가기 모드를 받지 않았습니다. 앱은 정상 설치됩니다."; msg="$msg (바로가기 설치 실패)"; fi
else
  echo "HMG-API 없음 → 바로가기 건너뜀 (앱은 설치됨)"
fi
toast "$msg"
exit 0
