# Aturan CI dan rahasia

- Workflow di `.github/workflows/`, berjalan pada push dan pull request.
- Langkah wajib: `./gradlew lintDebug testDebugUnitTest assembleDebug`.
- APK diunggah sebagai artifact.
- JDK sesuai kebutuhan Android Gradle Plugin yang dipakai.
- Keystore, kata sandi, API key, dan `local.properties` tidak boleh di-commit.
- Penandaan (signing) rilis memakai GitHub Secrets.
