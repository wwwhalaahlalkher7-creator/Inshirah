#!/usr/bin/env python3
"""Generate per-ayah timings from the khatma ZIP used by the app.

Usage (run from the project root; needs ffmpeg and the tool's requirements):
  git clone https://gitea.com/quraniio/quran-timing-helper.git
  pip install -r quran-timing-helper/requirements.txt
  python tools/make_timings.py khatma.zip quran-timing-helper [cuda|mps|cpu] [surah ...]
"""
import os, pathlib, shutil, subprocess, sys, zipfile

pack, tool = pathlib.Path(sys.argv[1]).resolve(), pathlib.Path(sys.argv[2]).resolve()
device = sys.argv[3] if len(sys.argv) > 3 else "auto"
surahs = [int(a) for a in sys.argv[4:]] or range(1, 115)
work = pathlib.Path("timing-work").resolve()
out = work / "timings" / "alzain"
assets = pathlib.Path("app/src/main/assets/timings").resolve()
for d in (out, assets):
    d.mkdir(parents=True, exist_ok=True)

with zipfile.ZipFile(pack) as z:
    names = {pathlib.PurePosixPath(n).name: n for n in z.namelist()}
    for n in surahs:
        target = out / f"{n:03d}.json"
        if not target.exists():
            opus, wav = work / f"{n:03d}.opus", work / f"{n:03d}.wav"
            opus.write_bytes(z.read(names[opus.name]))
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(opus),
                            "-ar", "16000", "-ac", "1", str(wav)], check=True)
            subprocess.run([sys.executable, str(tool / "quran_forced_align_full.py"),
                            "--chapter", str(n), "--audio", str(wav), "--out", str(target),
                            "--device", device, "--model", os.environ.get("MODEL", "large-v3")], check=True, cwd=work)
            opus.unlink()
            wav.unlink()
        shutil.copy(target, assets / target.name)
        print("done", n)
