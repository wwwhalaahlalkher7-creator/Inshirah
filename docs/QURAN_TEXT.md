# Quran text source, attribution, and packaging

Inshirah packages the Arabic `quran-simple` edition distributed by AlQuran Cloud. Its edition identifier is pinned to `quran-simple`; the build rejects a different edition or source endpoint. The edition identifies the Quran text as Tanzil Quran Text from **Tanzil.net**, under **Creative Commons Attribution 3.0** and Tanzil's additional terms. The exact Tanzil copyright and terms notice is embedded in the generated asset and checked by the build verifier.

Sources:

- Text distribution endpoint: `https://api.alquran.cloud/v1/quran/quran-simple`
- Original project and continuing source updates: [Tanzil.net](https://tanzil.net)
- Official text-license notice: [Tanzil Text License](https://tanzil.net/docs/Text_License)
- Edition identifier: `quran-simple`
- Required completeness: 114 surahs and 6,236 ayahs

Tanzil permits verbatim redistribution, prohibits changes to the Quran text, requires clearly identifying Tanzil as the source, and requires a link to `tanzil.net` so users can follow text updates. The full notice is retained in `quran.json`; the Quran screen also opens Tanzil.net through a visible source/terms link.

The build-time script is `scripts/fetch_quran.py`. It retries transient source failures, requires the exact edition identifier, validates the response shape and complete surah/ayah counts, writes the generated JSON atomically, and reports its SHA-256 digest. It removes only transport-level BOM/newline artifacts around a verse; it does not normalize, correct, or rewrite verse content. `scripts/verify_quran_asset.py` checks the source URL, edition, full license notice, all surahs, all ayahs, and non-empty verse text before Gradle starts.

The generated `app/src/main/assets/quran.json` is packaged into the APK. The installed app reads it locally through Android assets; it does not call AlQuran Cloud or Tanzil to display, read, or search the Quran. The generated asset is excluded from Git with `.gitignore` because CI prepares it reproducibly before Gradle and it is licensed text rather than source code.

Do not apply Arabic text normalization, punctuation replacement, spell correction, or other transformations to the displayed Quran text. Arabic normalization is used only on temporary search keys.
