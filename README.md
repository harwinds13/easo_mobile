# EASO Mobile Apps

Native Android (Kotlin) and iOS (Swift/SwiftUI) mobile apps for EASO client & service management.

These apps replace the Chrome browser extension, allowing clients to manage sessions from their phone.

## Structure

```
android-app/    # Native Android app (Kotlin, Material Design)
ios-app/        # Native iOS app (Swift, SwiftUI)
```

## Features

- Firebase Auth login (email/password)
- Dashboard: balance hours, active session status, elapsed timer
- Start/Stop service sessions (status: "created")
- Day preferences (preferred / non-preferred / neutral)
- Operator view for managing client sessions
- Pull-to-refresh, settings, change password
- Heartbeat check-in every 49 seconds

## Environment Setup

Both apps support **TEST** and **LIVE** Firebase environments.

### Android
1. Download `google-services.json` from Firebase Console
2. Place in `android-app/app/google-services.json`
3. Switch env in `Config.kt`: `private val env = Env.TEST` or `Env.LIVE`
4. Open in Android Studio → Gradle Sync → Run

### iOS
1. Download `GoogleService-Info.plist` from Firebase Console
2. Place in `ios-app/EASO/EASO/GoogleService-Info.plist`
3. Switch env in `AppConfig.swift`: `static let env: Environment = .test` or `.live`
4. Run `cd ios-app/EASO && pod install`
5. Open `EASO.xcworkspace` in Xcode → Run

## Firebase Projects
- **Test**: `easo-test-2` → `https://api-wjykzx6iea-nn.a.run.app`
- **Live**: `easo-sm` → `https://api-gikhrisvya-nn.a.run.app`

## Notes
- **No saveCookie** — mobile apps do not capture browser cookies
- Sessions created from mobile get status `"created"` (not `"running"`)
- `google-services.json` and `GoogleService-Info.plist` are gitignored (contain API keys)
