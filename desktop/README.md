# Nuvio Enhanced for Windows and Linux

This desktop project brings the Enhanced client screens, settings and Watch Party into the Kotlin desktop shell from [NuvioDesktop](https://github.com/bijraj/NuvioDesktop/tree/f2899f2f97ee54168c4983820fdb6a826e1cbd8e). The mobile Gradle project is one level up. Build desktop from this directory.

* On Linux x64 use JDK 25, the dependencies in [install-desktop-build-dependencies.sh](scripts/linux/install-desktop-build-dependencies.sh) and an empty local.properties file for the public defaults. Run `./gradlew :composeApp:createReleaseDistributable :composeApp:packageReleaseDeb -Pcompose.desktop.packaging.checkJdkVendor=false --no-configuration-cache`. The [Linux workflow](../.github/workflows/watch-party-linux.yml) also builds a Flatpak.
* On Windows x64 follow the [Windows workflow](../.github/workflows/watch-party-windows.yml) to fetch the exact libmpv runtime checked by SHA-256, install WebView2 SDK and create the portable application with JDK 25 and Visual Studio C++ build tools. Extract the entire ZIP before launching Nuvio.exe.
* The player uses native libmpv. Desktop seek previews use the ffmpeg executable when available. Mobile-specific decoder choices, OS services and permissions differ by platform.
* These packages use the Nuvio desktop application ID and data location. Back up your existing profile before switching versions.

To host or join a party see the [setup instructions](../README.md). Use separate accounts on a server with Watch Party enabled.
