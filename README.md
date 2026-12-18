# Reel

Reel is an open-source Android movie and TV discovery app for phones and Android TV. It uses TMDB for metadata and plays media from URL templates configured by the device owner. Reel ships with **no streams, provider catalog, or media service**: configure only content that you have permission to access.

## Features

- Trending, popular, recently released and currently airing shelves, genre discovery, multi-search, artwork, ratings, release dates, details and YouTube trailers from TMDB.
- TV season and episode selection.
- Media3/ExoPlayer playback for supported HTTP(S) media URLs.
- Separate metadata and playback configuration.
- Android TV launcher entry, remote-focusable shelves and controls, plus a responsive phone layout.
- TMDB bearer token and playback templates encrypted on-device.

## Build

1. Install Android Studio (current stable) and its Android SDK Platform 35 and Build Tools.
2. Clone this repository and open its root directory in Android Studio.
3. Allow Gradle sync to complete, then run the `app` configuration on a phone or Android TV emulator.
4. To build an APK from a terminal with JDK 17 installed, run `./gradlew assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The checked-in Gradle wrapper is the supported build entry point. The GitHub Actions workflow builds the debug APK on pushes and pull requests.

## Configure metadata

Create a TMDB account and request a TMDB API read access token. In Reel, open **Settings**, enter the token, and save it. Reel sends it as a bearer token over HTTPS and stores it in Android encrypted preferences. TMDB account approval and API terms apply. TMDB is an independent service; Reel is not endorsed by it.

## Configure playback

Reel does not include streams or locate media. Add a URL template for a source you own or are authorized to use:

- Movie: `https://media.example/movies/{tmdb_id}.mp4`
- Episode: `https://media.example/shows/{tmdb_id}/s{season}e{episode}.m3u8`

The supported tokens are `{tmdb_id}`, `{season}`, and `{episode}`. Only HTTP and HTTPS URLs are accepted. Reel uses Media3/ExoPlayer, so the actual server response must be a media format supported by the device's Media3 decoders. Availability, authentication, DRM, and server-specific URL schemes are not implemented. Reel does not bypass DRM or provide unauthorized content.

## Install

- **Phone:** install the debug APK with `adb install app/build/outputs/apk/debug/app-debug.apk`, or install a signed release APK through your preferred distribution method.
- **Android TV:** enable developer options and USB/network debugging, then use `adb install` with the same APK. The app registers a Leanback launcher entry and supports directional remote input.

## Architecture

`app/src/main/java/app/reel/data` contains TMDB networking, typed models, encrypted configuration storage, playback settings, and URL resolution. `ui` contains the Compose screens and view model. Metadata is fetched from TMDB independently from media playback. The app currently uses one Android Gradle module, organized into clear data and UI boundaries.

## Contributing

Issues and pull requests are welcome. Keep new playback integrations opt-in and limited to sources users are authorized to access. Add focused tests for parsing or other platform-independent behavior. Run `./gradlew testDebugUnitTest assembleDebug` before submitting changes.

## License and service notices

The project is licensed under the MIT License. TMDB metadata is subject to TMDB's terms and attribution requirements; see [TMDB's API terms](https://www.themoviedb.org/api-terms-of-use). This product uses the TMDB API but is not endorsed or certified by TMDB. Third-party media sources remain the responsibility of the user configuring them.

## Screenshots

Screenshots will be added after capture on supported phone and Android TV devices.
