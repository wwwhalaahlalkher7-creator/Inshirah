#!/usr/bin/env python3
"""Verify the generated Quran asset before Android compilation/package assembly."""
from __future__ import annotations

import hashlib
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
ASSET = ROOT / "app/src/main/assets/quran.json"
EXPECTED_AYAH_COUNTS = (7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,)


def main() -> int:
    if not ASSET.is_file():
        raise RuntimeError("Quran asset is missing. Run python3 scripts/fetch_quran.py first.")
    raw = ASSET.read_bytes()
    if not raw:
        raise RuntimeError("Quran asset is empty.")
    document = json.loads(raw.decode("utf-8"))
    if not isinstance(document, dict):
        raise RuntimeError("Quran asset root must be a JSON object.")
    notice = document.get("notice", "")
    if not isinstance(notice, str):
        raise RuntimeError("Tanzil notice must be a string.")
    required_notice_parts = (
        "Tanzil Quran Text",
        "Copyright (C) 2007-2021 Tanzil Project",
        "License: Creative Commons Attribution 3.0",
        "CHANGING IT IS NOT ALLOWED",
        "a link is made to tanzil.net",
        "http://tanzil.net/updates/",
    )
    if not all(part in notice for part in required_notice_parts):
        raise RuntimeError("The complete Tanzil attribution and terms notice is missing.")
    if document.get("source") != "https://api.alquran.cloud/v1/quran/quran-simple":
        raise RuntimeError("Unexpected Quran text source endpoint.")
    if document.get("edition") != "quran-simple":
        raise RuntimeError("Unexpected Quran edition identifier.")
    if document.get("mushaf") != "madani-604":
        raise RuntimeError("Quran asset must include the Madani 604-page mapping.")
    surahs = document.get("surahs")
    if not isinstance(surahs, list) or len(surahs) != 114:
        raise RuntimeError("The bundled text must contain exactly 114 surahs.")
    total = 0
    previous_page = 0
    first_page = 0
    for index, surah in enumerate(surahs, start=1):
        if not isinstance(surah, dict):
            raise RuntimeError(f"Malformed surah record at index {index}.")
        if not isinstance(surah.get("name"), str) or not surah["name"].strip():
            raise RuntimeError(f"Missing surah name at index {index}.")
        ayahs = surah.get("ayahs")
        expected_count = EXPECTED_AYAH_COUNTS[index - 1]
        if not isinstance(ayahs, list) or len(ayahs) != expected_count:
            raise RuntimeError(f"Surah {index} must contain {expected_count} ayahs.")
        if any(not isinstance(ayah, str) or not ayah.strip() or "\0" in ayah for ayah in ayahs):
            raise RuntimeError(f"Invalid verse text in surah {index}.")
        pages = surah.get("pages")
        if not isinstance(pages, list) or len(pages) != len(ayahs):
            raise RuntimeError(f"Surah {index} has incomplete Madani page mapping.")
        for ayah_index, page in enumerate(pages, start=1):
            if not isinstance(page, int) or not 1 <= page <= 604 or page < previous_page:
                raise RuntimeError(f"Invalid or out-of-order Mushaf page at {index}:{ayah_index}.")
            if first_page == 0:
                first_page = page
            previous_page = page
        total += len(ayahs)
    if total != 6236:
        raise RuntimeError(f"Expected 6236 verses; found {total}.")
    if first_page != 1 or previous_page != 604:
        raise RuntimeError(f"Expected Madani page span 1..604; found {first_page}..{previous_page}.")
    digest = hashlib.sha256(raw).hexdigest()
    print(f"Quran asset verification passed: 114 surahs, 6236 ayahs; SHA-256={digest}")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, UnicodeError, json.JSONDecodeError, RuntimeError) as error:
        print(f"QURAN ASSET CHECK FAILED: {error}", file=sys.stderr)
        raise SystemExit(1)
