# Media Lab

Offline Android media toolkit in a Nothing inspired dot style. Pick files through Android's document picker, process them on the device, and choose where to save the result.

## Tools

Compress, Convert, Trim, Merge, Extract audio, Metadata, Resize, Remove EXIF, and Batch conversion. Common inputs include MP3, FLAC, WAV, MP4, WebM, PNG, JPEG, and WebP. Actual conversion availability depends on the codecs present in the bundled FFmpeg build. Merge expects files of the same kind with matching streams.

## Build

Use JDK 17 and Android SDK 36. Run `./gradlew testDebugUnitTest assembleDebug`. Install `app/build/outputs/apk/debug/app-debug.apk` with `adb install -r`.

Every push to `main` runs tests, builds an installable preview APK, and creates a GitHub Release tagged `v1.0.<run number>`. The workflow sets the APK version name to the same version. Preview APKs use the Android debug signing key; configure a private release keystore before store distribution.

Media processing uses [FFmpegKit Maintained](https://github.com/ffmpegkit-maintained/ffmpeg) with GPL codecs. This project is distributed under GPL-3.0.
