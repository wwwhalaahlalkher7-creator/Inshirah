#!/usr/bin/env python3
"""Fetch the complete Tanzil simple Quran text for packaging as an offline APK asset.

The app itself never calls this API. This script runs only during source preparation/build.
The text is copied verbatim; do not edit, normalize, or reformat any verse text.
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import time
import urllib.error
import urllib.request

URL = "https://api.alquran.cloud/v1/quran/quran-simple"
OUT = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/quran.json"
EXPECTED_SURAHS = 114
EXPECTED_AYAHS = 6236
EXPECTED_AYAH_COUNTS = (7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,)
NOTICE = "\n".join((
    "Tanzil Quran Text",
    "Copyright (C) 2007-2021 Tanzil Project",
    "License: Creative Commons Attribution 3.0",
    "",
    "This copy of the Quran text is carefully produced, highly",
    "verified and continuously monitored by a group of specialists",
    "in Tanzil Project.",
    "",
    "TERMS OF USE:",
    "",
    "- Permission is granted to copy and distribute verbatim copies",
    "  of this text, but CHANGING IT IS NOT ALLOWED.",
    "",
    "- This Quran text can be used in any website or application,",
    "  provided that its source (Tanzil Project) is clearly indicated,",
    "  and a link is made to tanzil.net to enable users to keep",
    "  track of changes.",
    "",
    "- This copyright notice shall be included in all verbatim copies",
    "  of the text, and shall be reproduced appropriately in all files",
    "  derived from or containing substantial portion of this text.",
    "",
    "Please check updates at: http://tanzil.net/updates/",
))


def fetch_payload() -> dict:
    last_error: Exception | None = None
    for attempt in range(1, 5):
        request = urllib.request.Request(
            URL,
            headers={
                "User-Agent": "Inshirah-Android-build/0.9.2 (+offline-Quran-asset)",
                "Accept": "application/json",
            },
        )
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                if response.status != 200:
                    raise RuntimeError(f"Quran source returned HTTP {response.status}")
                payload = json.load(response)
            if payload.get("code") != 200 or not isinstance(payload.get("data"), dict):
                raise RuntimeError("Quran source returned an unsuccessful or malformed response")
            return payload["data"]
        except (urllib.error.URLError, TimeoutError, json.JSONDecodeError, RuntimeError) as error:
            last_error = error
            if attempt < 4:
                wait = attempt * 3
                print(f"Quran source attempt {attempt}/4 failed: {error}; retrying in {wait}s")
                time.sleep(wait)
    raise RuntimeError(f"Unable to fetch Quran source after 4 attempts: {last_error}")


FONT_URL = "https://raw.githubusercontent.com/google/fonts/main/ofl/amiriquran/AmiriQuran-Regular.ttf"


def fetch_display(data: dict) -> list[list[str]]:
    """Uthmani text for display. The API prefixes the basmala to verse 1; it is shown separately."""
    global URL
    simple, URL = URL, URL.replace("quran-simple", "quran-uthmani")
    try:
        surahs = fetch_payload()["surahs"]
    finally:
        URL = simple
    result = []
    for number, surah in enumerate(surahs, start=1):
        texts = [a["text"].lstrip("\ufeff").rstrip("\r\n") for a in surah["ayahs"]]
        if len(texts) != EXPECTED_AYAH_COUNTS[number - 1]:
            raise SystemExit(f"Uthmani verse count mismatch in surah {number}")
        words = texts[0].split(" ")
        first = "".join(c for c in words[0] if "\u0621" <= c <= "\u064a" and c != "\u0640")
        if number not in (1, 9) and first == "بسم" and len(words) > 4:
            texts[0] = " ".join(words[4:])
        result.append(texts)
    font = OUT.parent / "fonts/quran.ttf"
    font.parent.mkdir(parents=True, exist_ok=True)
    urllib.request.urlretrieve(FONT_URL, font)
    return result


def main() -> int:
    data = fetch_payload()
    edition = data.get("edition") or {}
    identifier = edition.get("identifier") if isinstance(edition, dict) else None
    if identifier != "quran-simple":
        raise SystemExit(f"Unexpected Quran edition: {identifier!r}; expected 'quran-simple'")

    source_surahs = data.get("surahs")
    if not isinstance(source_surahs, list) or len(source_surahs) != EXPECTED_SURAHS:
        raise SystemExit(f"Unexpected Quran surah list: expected {EXPECTED_SURAHS}")

    display = fetch_display(data)
    surahs: list[dict[str, object]] = []
    ayah_count = 0
    previous_page = 0
    first_page = 0
    for index, source_surah in enumerate(source_surahs, start=1):
        if not isinstance(source_surah, dict):
            raise SystemExit(f"Malformed surah record at index {index}")
        name = source_surah.get("name")
        source_number = source_surah.get("number")
        source_ayahs = source_surah.get("ayahs")
        expected_count = EXPECTED_AYAH_COUNTS[index - 1]
        if source_number is not None and source_number != index:
            raise SystemExit(f"Unexpected source surah number at index {index}: {source_number!r}")
        if not isinstance(name, str) or not name.strip() or not isinstance(source_ayahs, list):
            raise SystemExit(f"Malformed surah {index}: missing name or ayahs")
        if len(source_ayahs) != expected_count:
            raise SystemExit(f"Surah {index} must contain {expected_count} ayahs; found {len(source_ayahs)}")

        ayahs: list[str] = []
        pages: list[int] = []
        for ayah_index, source_ayah in enumerate(source_ayahs, start=1):
            text = source_ayah.get("text") if isinstance(source_ayah, dict) else None
            source_ayah_number = source_ayah.get("numberInSurah") if isinstance(source_ayah, dict) else None
            if source_ayah_number is not None and source_ayah_number != ayah_index:
                raise SystemExit(f"Unexpected verse number at {index}:{ayah_index}: {source_ayah_number!r}")
            if not isinstance(text, str) or not text.strip():
                raise SystemExit(f"Malformed verse at {index}:{ayah_index}")
            page = source_ayah.get("page") if isinstance(source_ayah, dict) else None
            if not isinstance(page, int) or not 1 <= page <= 604:
                raise SystemExit(f"Missing or invalid Madani Mushaf page for verse {index}:{ayah_index}: {page!r}")
            if page < previous_page:
                raise SystemExit(f"Madani page sequence moved backwards at verse {index}:{ayah_index}")
            if first_page == 0:
                first_page = page
            previous_page = page
            pages.append(page)
            # Remove only transport BOM/newline artifacts. Verse content stays verbatim.
            ayahs.append(text.lstrip("\ufeff").rstrip("\r\n"))
        ayah_count += len(ayahs)
        surahs.append({"name": name, "ayahs": ayahs, "pages": pages, "display": display[index - 1],
                       "makki": source_surah.get("revelationType") == "Meccan",
                       "juz": [a["juz"] for a in source_ayahs]})

    if ayah_count != EXPECTED_AYAHS:
        raise SystemExit(f"Unexpected Quran text: {len(surahs)} surahs, {ayah_count} ayahs")
    if first_page != 1 or previous_page != 604:
        raise SystemExit(f"Unexpected Madani Mushaf page span: {first_page}..{previous_page}")

    document = {"notice": NOTICE, "source": URL, "edition": identifier or "quran-simple", "mushaf": "madani-604", "surahs": surahs}
    encoded = json.dumps(document, ensure_ascii=False, separators=(",", ":")) + "\n"
    OUT.parent.mkdir(parents=True, exist_ok=True)
    temporary = OUT.with_suffix(".json.tmp")
    temporary.write_text(encoded, encoding="utf-8", newline="\n")
    temporary.replace(OUT)
    digest = hashlib.sha256(OUT.read_bytes()).hexdigest()
    print(f"Quran asset ready: {len(surahs)} surahs, {ayah_count} ayahs; SHA-256={digest}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
