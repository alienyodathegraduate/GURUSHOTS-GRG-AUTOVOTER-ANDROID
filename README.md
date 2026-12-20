# GuruShots Auto Voter for Android

GuruShots Auto Voter is an Android app for manually managing and voting in GuruShots challenges. It provides a simple, mobile-friendly challenge list with user-initiated, one-shot voting.

## Features

- GuruShots account sign-in through the integrated Android WebView.
- View active challenges in a mobile-friendly list.
- See the remaining time for each challenge.
- Challenges are ordered by remaining time.
- Manual, one-shot voting initiated by the user.
- Refresh the challenge list when needed.
- CLOSE button to exit the application after use.
- GRG-branded application icon and interface.

Voting is user-initiated. The application does not automatically vote in the background.

## Screenshots

### Main Interface

![GRG AutoVoter V2 - Main Interface](docs/screenshots/Screenshot%202026-12-20%20113310.png)

### Challenge List

![GRG AutoVoter V2 - Challenge List](docs/screenshots/Screenshot%202026-12-20%20113337.png)

## Android Requirements

- Android 8.0 (API 26) or later.
- Internet connection.
- A valid GuruShots account.

## Build Requirements

- Android Studio or Android SDK.
- JDK 17 or later.
- Gradle Wrapper included in this repository.

## Build from Source

Clone the repository:

    git clone https://github.com/alienyodathegraduate/GURUSHOTS-GRG-AUTOVOTER-ANDROID.git
    cd GURUSHOTS-GRG-AUTOVOTER-ANDROID

Build the debug APK on Windows:

    .\gradlew.bat assembleDebug

Build the debug APK on macOS or Linux:

    ./gradlew assembleDebug

The generated APK is located at:

`app/build/outputs/apk/debug/app-debug.apk`

## Application Information

| Property | Value |
|---|---|
| Application ID | `com.grg.autovoter.v2` |
| Version | `0.2.1` |
| Version Code | `1` |
| Minimum Android SDK | `26` |
| Target Android SDK | `35` |
| Compile Android SDK | `36` |

## Privacy and Security

- Do not commit passwords, signing keys, local SDK configuration, or private credentials.
- Local Gradle and Android build files are excluded through `.gitignore`.
- Users should review the permissions and account access they grant to the application.

## Third-Party Disclaimer

GRG applications are independent, third-party projects developed for users of the GuruShots platform.

They are not affiliated with, associated with, sponsored by, endorsed by, or officially connected to GuruShots or its owners, operators, or affiliates.

These applications are not official GuruShots products, services, or releases.

The name GuruShots and all related trademarks, logos, and brand assets are the property of their respective owners. Their use in these applications is solely for identification and compatibility purposes and does not imply any official relationship, authorization, or endorsement.

GRG applications are independently developed and maintained. GuruShots is not responsible for their functionality, availability, or operation.

## License

No license has been specified yet. All rights are reserved unless a license is added to this repository.