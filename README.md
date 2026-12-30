# DevFlip

**Flip. Debug. Repeat.** Android 12 이상에서 개발자 옵션, USB 디버깅, USB 전원 연결 중 화면 유지를 함께 전환합니다. 초기 설정 후에는 홈 위젯이나 퀵패널 타일만으로 사용할 수 있습니다.

## 설치와 권한

개발 소스는 `develop` 브랜치에 있습니다. PC에 Android SDK와 JDK 17 이상을 준비하고, 휴대폰에서 개발자 옵션과 USB 디버깅을 켠 뒤 신뢰하는 PC의 연결을 승인하세요.

```sh
git switch develop
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell "pm grant app.devflip android.permission.WRITE_SECURE_SETTINGS && am start -n app.devflip/.MainActivity"
```

다른 시스템 설정도 바꿀 수 있는 강력한 권한입니다. 신뢰하는 빌드에만 부여하세요. 권한 해제는 USB 디버깅을 켜고 `adb shell pm revoke app.devflip android.permission.WRITE_SECURE_SETTINGS`를 실행하세요. 해제해도 변경한 설정은 복원되지 않습니다.

## 사용 시 주의

- OFF는 현재 USB 디버깅 연결을 끊습니다. 다시 연결되지 않으면 휴대폰 설정에서 개발자 옵션과 USB 디버깅을 직접 켜세요.
- 화면 유지 연동은 USB 전원에만 적용하며, 다른 충전 방식의 기존 설정은 보존합니다. 무선 디버깅과 절전 모드는 제어하지 않습니다.
- Android 17 등에서 시스템이 실제 상태를 숨기면 확인 불가로 표시합니다. One UI 보안 설정이나 관리 정책에 따라 변경이 제한될 수 있습니다.
