# 팰리세이드 LX2 — 핸들 ★ 즐겨찾기 메뉴

핸들의 별(★) 버튼을 누르면 **안드로이드 오토·맵·미디어·라디오·전화·음성메모·공조·환경설정**을
고르는 팝업 메뉴가 뜹니다. ccNC(Gen5W) + NEMESIS + HMG-API 환경용.

## 동작 방식
- HMG-API의 `star_key` 기능으로 ★ 버튼에 **이 앱(즐겨찾기 메뉴)** 을 등록합니다.
- 브로드캐스트 가로채기 같은 꼼수 없이 HMG-API가 정식으로 라우팅 → 안정적.
- 순정 전체 메뉴에도 '즐겨찾기 메뉴'로 추가됩니다.

## 전제조건 (차량에 이미 설치돼 있어야 함)
- NEMESIS 1.17+ (LivePatch)
- HMG-API 1.1.0+

## 빌드 (GitHub Actions — 로컬 SDK 불필요)
1. 이 저장소를 본인 GitHub에 올리면 Actions가 자동 빌드합니다.
   - 서명키는 빌드 때 자동 생성(secret 불필요).
2. Actions 탭 → 최신 실행 → Artifacts의 **favmenu-usb.zip** 다운로드
   (또는 Releases의 `v1.0.0-<N>` 자산).

### 로컬 빌드(선택)
Android SDK build-tools + `platforms/android-19/android.jar` 준비 후:
```
ANDROID_BUILD_TOOLS=<build-tools경로> TOOLS=<android-19.jar 있는 폴더> \
SIGN_KEY=key.pem SIGN_CERT=cert.pem sh build.sh
```

## 설치 (차량)
1. `favmenu-usb.zip`을 풀어 **FAT32/exFAT USB 루트**에 복사 (NEMESIS.data + packages/…)
2. USB 꽂고 **NEMESIS USB 설치**
3. 재시작
4. **HMG-API 앱 → 버튼 설정**에서 핸들 **★(커스텀) 버튼**에 **'즐겨찾기 메뉴'** 지정
   - 또는 ccNC 환경설정의 버튼 설정에서 ★ 지정
5. 이제 ★ 누르면 메뉴 팝업 → 앱 탭해서 실행

## 메뉴 바꾸기
`app/src/com/ccnc/favmenu/Targets.java`의 `LIST` 배열만 수정하면 목록·순서·추가 가능.
각 항목은 `{표시이름, 패키지, 액티비티클래스, 종류}`. (맵은 순정 내비 전면 호출 처리 포함)

## 라이선스
MIT. 빌드 머신·서명 방식은 android-auto-overlay-palisade(MIT) 참고.
