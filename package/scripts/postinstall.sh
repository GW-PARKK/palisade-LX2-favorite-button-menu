#!/system/bin/sh
# 안드로이드는 새로 깐 앱이 한 번 실행되기 전까지 방송을 주지 않는다. 앱을 한 번 깨워서 ★ ☆ 버튼이 바로 동작하게 한다.
[ "$(getprop sys.boot_completed)" = 1 ] || exit 0
am broadcast --include-stopped-packages -n com.ccnc.favmenu/.StarReceiver -a com.ccnc.favmenu.WAKE >/dev/null 2>&1
am broadcast -a com.hkmc.intent.action.TOAST \
  -e com.hkmc.intent.extra.TOAST_MESSAGE "즐겨찾기 메뉴를 설치했습니다. 핸들 ★ 또는 내비 ☆를 길게 눌러 보세요" \
  --ez com.hkmc.intent.extra.TOAST_POPUPSHOWING true >/dev/null 2>&1
exit 0
