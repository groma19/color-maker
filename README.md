# Color Maker

A free, open-source Android app that tells painters which of their own paints to mix, and in what proportions, to reach a target colour picked from a colour wheel or a photo.

Supports acrylic, oil and egg tempera, for easel and wall painting.

- Pick a target from a colour wheel, a camera photo or a gallery image, with area or exact-pixel sampling and correction for the light using your white paint.
- Recipes of 1 to 5 paints, ranked by closeness and simplicity, in practical whole parts.
- Edit a recipe freely, or keep the target and let the app re-balance the other paints.
- Your own palettes: photograph each paint from the tube and as a tint with white to calibrate it.
- Amounts in parts, grams, drops or, for walls, millilitres for the volume you need.
- Save and share recipes; mixing tips and notes on how each medium dries.

Colour prediction uses a spectral Kubelka–Munk model written for this project, with no licensed data.

See [docs/DESIGN.md](docs/DESIGN.md) for the design.

## Download

Signed release APKs are in [releases/](releases). Download the newest one on an Android phone and open it to install, allowing installs from that source when asked. A newer release installs over an older one and keeps your palettes and recipes.

## Building

You need [Android Studio](https://developer.android.com/studio), which brings Java and the Android SDK. The app runs on Android 9 or newer.

**In Android Studio:** open the project folder, wait for the Gradle sync, then press **Run** with a phone (USB debugging on) or an emulator connected.

**From a terminal:**

```
./gradlew :app:assembleDebug
```

The app is written to `app/build/outputs/apk/debug/app-debug.apk`. Copy it to a phone and open it there to install, allowing installs from that source when asked.

If Java isn't on your PATH, use the one bundled with Android Studio, for example on Linux:

```
JAVA_HOME=/opt/android-studio/jbr ./gradlew :app:assembleDebug
```

To run the tests:

```
./gradlew :engine:test :app:testDebugUnitTest
```

Debug builds are signed with a development key that is different on every computer. A phone won't install a build from another computer over an existing one; uninstall first, which deletes the app's palettes and recipes.

## License

[MIT](LICENSE)
