# phone2

An Android launcher, built in Kotlin and Jetpack Compose, with its design system designed in
[OpenPencil](https://openpencil.dev) in the same repo.

```
launcher/       the launcher app (:launcher)
designsystem/   Compose theme, tokens and components (:designsystem)
design/         phone2.fig, design tokens, specs, OpenPencil MCP tools
```

## Build

Needs JDK 17+ and the Android SDK (compileSdk 37, minSdk 31).

```sh
./gradlew :launcher:installDebug
```

Then press Home and choose **phone2** as the default home app.

## Release

Releases are minified and signed with your own key. Copy `keystore.properties.example` to
`keystore.properties` (git-ignored), point it at your keystore, then on `main`:

```sh
scripts/release.sh 0.3 "Release notes"
```

Installed launchers update themselves from the latest GitHub release, but only to an APK signed
with the same key as the installed one, so keep the keystore and its passwords backed up.

## Design

Open `design/phone2.fig` in OpenPencil. Tokens in `design/tokens/` are mirrored in
`designsystem/`; see [`design/README.md`](design/README.md).
