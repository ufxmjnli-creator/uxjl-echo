#!/usr/bin/env python3
"""
Echo App Dictionary Sync Tool (Data/Code Decoupled)
Fetches optional community package-to-category datasets (e.g., Unlicense 19K Play categories)
and compiles them into a compact gzipped TSV asset (`app/src/main/assets/app_dict_legacy.tsv.gz`)
used strictly as Layer 3 fallback (after Layer 1 active curated table & Layer 2 live Android API).

Usage:
  python3 tools/sync_app_dict.py
"""

import gzip
import json
import os
import urllib.request

USER_AGENT = "uxjl-echo-dict-sync/1.4"
PLAY_CATEGORIES_URL = (
    "https://raw.githubusercontent.com/heysupratim/android-app-categories/master/apps_with_category.txt"
)
OUT_PATH = os.path.join("app", "src", "main", "assets", "app_dict_legacy.tsv.gz")

PLAY_TO_ECHO = {
    "COMMUNICATION": "SOCIAL",
    "SOCIAL": "SOCIAL",
    "DATING": "SOCIAL",
    "FINANCE": "FINANCE",
    "SHOPPING": "SHOPPING",
    "FOOD_AND_DRINK": "SHOPPING",
    "TRAVEL_AND_LOCAL": "SHOPPING",
    "MAPS_AND_NAVIGATION": "SHOPPING",
    "PRODUCTIVITY": "TOOLS",
    "TOOLS": "TOOLS",
    "BUSINESS": "TOOLS",
    "EDUCATION": "TOOLS",
    "NEWS_AND_MAGAZINES": "NEWS",
    "ENTERTAINMENT": "NEWS",
    "VIDEO_PLAYERS": "NEWS",
    "MUSIC_AND_AUDIO": "NEWS",
    "BOOKS_AND_REFERENCE": "NEWS",
    "COMICS": "NEWS",
}


def map_category(raw_cat: str) -> str:
    key = raw_cat.strip().upper().replace(" ", "_")
    if key.startswith("GAME"):
        return "NEWS"
    return PLAY_TO_ECHO.get(key, "OTHER")


def main() -> None:
    req = urllib.request.Request(PLAY_CATEGORIES_URL, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=20) as resp:
        raw = resp.read().decode("utf-8", errors="ignore").strip()

    entries = {}
    if raw.startswith("{"):
        data = json.loads(raw)
        for pkg, cat in data.items():
            if isinstance(pkg, str) and isinstance(cat, str) and "." in pkg:
                mapped = map_category(cat)
                if mapped != "OTHER":
                    entries[pkg.strip()] = mapped
    else:
        for line in raw.splitlines():
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.replace(",", "\t").split("\t")
            if len(parts) >= 2 and "." in parts[0]:
                mapped = map_category(parts[1])
                if mapped != "OTHER":
                    entries[parts[0].strip()] = mapped

    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with gzip.open(OUT_PATH, "wt", encoding="utf-8", compresslevel=9) as gz:
        for pkg in sorted(entries):
            gz.write(f"{pkg}\t{entries[pkg]}\n")

    size_kb = os.path.getsize(OUT_PATH) / 1024.0
    print(f"Synced {len(entries)} fallback app categories -> {OUT_PATH} ({size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
