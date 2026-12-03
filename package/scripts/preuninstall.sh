#!/system/bin/sh
update=no
case "$(cat /proc/$PPID/cmdline 2>/dev/null)" in
  *uninstall*) ;;
  *) grep -q "^id=com.ccnc.favmenu\$" "${ROOT:-}/data/local/tmp/nemesis/stage/com.ccnc.favmenu/NEMESIS.data" 2>/dev/null && update=yes ;;
esac
if [ $update = no ] && [ -f mod/id ]; then
  ID=$(cat mod/id); H=${ROOT:-}/system/bin/hmgapid
  if [ -d "${ROOT:-}/data/hmgapi/mods/$ID" ] && [ -x "$H" ]; then
    "$H" ping >/dev/null 2>&1 || "$H" daemon >/dev/null 2>&1
    "$H" engine remove "$ID" --from-nemesis && { "$H" engine apply || echo "HMG-API 앱에서 변경 적용을 눌러 주세요"; } \
      || echo "HMG-API가 바로가기를 빼지 못했습니다: HMG-API 앱에서 지워 주세요"
  fi
fi
exit 0
