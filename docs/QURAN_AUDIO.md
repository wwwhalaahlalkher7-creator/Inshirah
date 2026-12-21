# Quran audio — offline-only policy

## User-visible behavior

- There is no streaming player and no audio URL is passed to Media3.
- Reader search and catalogue requests happen only after an explicit user action in the Quran audio library.
- A selected reciter is downloaded to `filesDir/quran_audio/<reader-code>/`; playback uses local `file://` URIs only.
- Download state is recorded per surah. Completed files remain available after a cancelled download, and the next attempt skips valid files and continues the package.
- A size estimate is shown before the user confirms a download. The repository checks available app-private storage before starting when the provider supplies file sizes.
- Audio is not bundled into the APK, and does not require a broad storage permission because it stays in the app-private directory.
- The default list contains Ayman Rushdy Swaid, Alzain Muhammad Ahmad, and Abdulrahman Al-Sudais. Extra readers are searched only when the user enters a query.

## Source and metadata

The integration uses the public MP3Quran v4 JSON API for reciter discovery, recitation metadata, download URLs, byte sizes, and optional ayah timing metadata. Its current documentation describes the API as read-only and keyless. Download URLs are resolved before a user confirms, but audio bytes are fetched only during the confirmed download operation. See [MP3Quran API](https://docs.mp3quran.net/) and [download guidance](https://docs.mp3quran.net/play-audio).

The API documentation does not, by itself, establish that every underlying recording may be redistributed by a third-party app. Before a public release that exposes downloads, confirm the recording-specific permissions/terms with the provider or rights holders. Do not package or mirror recordings in the APK or project repository.

## Timing and highlighting

When a selected recording exposes ayah timing metadata, the app downloads the timing JSON as a small sidecar beside the MP3. The player uses milliseconds from the local audio timeline to highlight the active ayah and automatically scroll to its page. Timings are metadata, not Quran text; the displayed verse strings remain the bundled Tanzil text unchanged. The API notes that timing data can be automatically generated, so it is used as a visual aid and should not be treated as a recitation correctness authority.

## Background playback

Media3 ExoPlayer is hosted by `QuranPlaybackService`, a `MediaSessionService`. The system media notification exposes playback controls; the playlist contains only downloaded local audio files. The service can continue while the activity is dismissed from Recents when playback is active. A user/system force-stop, power restriction, or explicit stop can end the service.

## Notification audio

Prayer and adhkar reminders have separate fixed-default Android notification channels. Android owns the final channel controls; an app cannot prevent a user from overriding a sound or disabling a channel in system settings. The current prayer channel uses the existing bundled Inshirah chime as a temporary fallback. Replace it only after adding a rights-cleared full Adhan recording from the Haram and using a new channel ID so Android applies the new sound to existing installations.
