#!/usr/bin/env python3
"""Echo App Dictionary Sync Tool (Verified against live GitHub schemas)."""
import gzip, json, os, urllib.request

UA = "uxjl-echo-dict-sync/1.5"
PLAY_URL = "https://raw.githubusercontent.com/heysupratim/android-app-categories/master/apps_with_category.txt"
OUT_PATH = os.path.join("app", "src", "main", "assets", "app_dict_legacy.tsv.gz")

PLAY_TYPE_MAP = {
    "Communication": "SOCIAL", "Social": "SOCIAL", "Dating": "SOCIAL",
    "Finance": "FINANCE",
    "Shopping": "SHOPPING", "Food & Drink": "SHOPPING", "Travel & Local": "SHOPPING",
    "Maps & Navigation": "SHOPPING", "Auto & Vehicles": "SHOPPING", "House & Home": "SHOPPING",
    "Transportation": "SHOPPING", "Transport": "SHOPPING",
    "Productivity": "TOOLS", "Tools": "TOOLS", "Business": "TOOLS", "Education": "TOOLS",
    "Weather": "TOOLS", "Personalization": "TOOLS", "Libraries & Demo": "TOOLS",
    "Health & Fitness": "TOOLS", "Medical": "TOOLS",
    "News & Magazines": "NEWS", "Entertainment": "NEWS", "Video Players & Editors": "NEWS",
    "Media & Video": "NEWS", "Media & Videos": "NEWS", "Music & Audio": "NEWS",
    "Books & Reference": "NEWS", "Comics": "NEWS", "Photography": "NEWS",
    "Sports": "NEWS", "Art & Design": "NEWS", "Lifestyle": "NEWS",
    "Beauty": "NEWS", "Events": "NEWS", "Parenting": "NEWS", "Brain Games": "NEWS",
}
GAME_TYPES = {
    "Action", "Adventure", "Arcade", "Board", "Card", "Casino", "Casual",
    "Educational", "Music", "Puzzle", "Racing", "Role Playing", "Simulation",
    "Strategy", "Trivia", "Word"
}

def main():
    if os.path.exists(OUT_PATH) and os.path.getsize(OUT_PATH) > 100_000:
        print(f"Pre-bundled {OUT_PATH} already present ({os.path.getsize(OUT_PATH)/1024:.1f} KB), skipping fetch.")
        return
    req = urllib.request.Request(PLAY_URL, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=20) as r:
        play_apps = json.loads(r.read().decode("utf-8", errors="ignore")).get("apps", [])
    entries = {}
    for item in play_apps:
        pkg = (item.get("packagename") or "").strip()
        typ = (item.get("type") or "").strip()
        if not pkg or "." not in pkg:
            continue
        cat = "NEWS" if (typ.startswith("Game") or typ in GAME_TYPES) else PLAY_TYPE_MAP.get(typ)
        if cat:
            entries[pkg] = cat
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with gzip.open(OUT_PATH, "wt", encoding="utf-8", compresslevel=9) as gz:
        for pkg in sorted(entries):
            gz.write(f"{pkg}\t{entries[pkg]}\n")
    print(f"Synced {len(entries)} fallback entries -> {OUT_PATH} ({os.path.getsize(OUT_PATH)/1024:.1f} KB)")

if __name__ == "__main__":
    main()
