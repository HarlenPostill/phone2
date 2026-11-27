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

## Design

Open `design/phone2.fig` in OpenPencil. Tokens in `design/tokens/` are mirrored in
`designsystem/`; see [`design/README.md`](design/README.md).
