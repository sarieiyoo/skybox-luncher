# Skybox Launcher (prototype)

Android 10+ prototype for selecting six skybox-face images and editing/storing a JSON text configuration.

## Important limitation
This app does **not** modify the Roblox APK, inject code, or apply Fast Flags to Roblox. Selecting images here does not make them appear in Roblox. Roblox client-side support and allowed Fast Flags must be independently verified. The JSON editor is currently a local configuration workspace only.

## Build
The GitHub Actions workflow builds a debug APK on pushes to `main` or when manually dispatched:
1. Open the repository's **Actions** tab.
2. Select **Build Android APK**.
3. Run workflow if needed.
4. Download the `SkyboxLauncher-debug` artifact.
