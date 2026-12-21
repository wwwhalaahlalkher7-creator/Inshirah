#!/usr/bin/env python3
"""Download the Tanzil 'simple' Quran text (via AlQuran Cloud) into the app assets, verbatim."""
import json
import pathlib
import urllib.request

URL = "https://api.alquran.cloud/v1/quran/quran-simple"
OUT = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/quran.json"

request = urllib.request.Request(URL, headers={"User-Agent": "Inshirah-build"})
with urllib.request.urlopen(request, timeout=90) as response:
    data = json.load(response)["data"]
surahs = [
    {"name": s["name"], "ayahs": [a["text"].lstrip("\ufeff").rstrip("\n") for a in s["ayahs"]]}
    for s in data["surahs"]
]
count = sum(len(s["ayahs"]) for s in surahs)
if len(surahs) != 114 or count != 6236:
    raise SystemExit(f"Unexpected Quran data: {len(surahs)} surahs, {count} ayahs")
OUT.parent.mkdir(parents=True, exist_ok=True)
notice = "Tanzil Quran Text - tanzil.net - CC BY 3.0 - verbatim copy, changing it is not allowed"
OUT.write_text(json.dumps({"notice": notice, "surahs": surahs}, ensure_ascii=False), encoding="utf-8")
print(f"Quran asset ready: 114 surahs, {count} ayahs")
