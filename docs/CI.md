# CI troubleshooting

The first workflow attempt failed before Gradle compilation. The root cause was `android-actions/setup-android@v3` invoking `sdkmanager tools`; the Android command-line package index no longer contains the retired legacy `tools` package. This was not a Kotlin or application build failure. The workflow now uses the Android SDK preinstalled on `ubuntu-latest`, accepts licenses, and installs only `platforms;android-35` and `build-tools;35.0.0`.
