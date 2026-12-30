#!/usr/bin/env python3
"""
Echo (top.uxjl.echo) Gate A Static Parameter, Design-System & WCAG/APCA Verifier.
Runs in Termux, local Linux, or GitHub Actions CI with Python 3 stdlib only.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/top/uxjl/echo"
UI_FILES = [SRC / "MainActivity.kt"] + sorted(
    p for p in (SRC / "ui").rglob("*.kt") if p.name != "EchoTheme.kt"
)
THEME_FILE = SRC / "ui/theme/EchoTheme.kt"
BUILD_GRADLE = ROOT / "app/build.gradle.kts"


def hex_to_rgb(h: str) -> tuple[int, int, int]:
    h = h.lstrip("#")
    if len(h) == 8:
        h = h[2:]
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)


def composite_argb(argb_hex: str, bg_hex: str) -> str:
    h = argb_hex.lstrip("#")
    if len(h) == 6:
        return "#" + h
    a = int(h[0:2], 16) / 255.0
    fr, fg, fb = int(h[2:4], 16), int(h[4:6], 16), int(h[6:8], 16)
    br, bg, bb = hex_to_rgb(bg_hex)
    r = round(fr * a + br * (1.0 - a))
    g = round(fg * a + bg * (1.0 - a))
    b = round(fb * a + bb * (1.0 - a))
    return f"#{r:02X}{g:02X}{b:02X}"


def rel_lum(rgb: tuple[int, int, int]) -> float:
    def f(c: int) -> float:
        x = c / 255.0
        return x / 12.92 if x <= 0.03928 else ((x + 0.055) / 1.055) ** 2.4

    r, g, b = rgb
    return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)


def wcag_ratio(fg: str, bg: str) -> float:
    l1, l2 = rel_lum(hex_to_rgb(fg)), rel_lum(hex_to_rgb(bg))
    if l1 < l2:
        l1, l2 = l2, l1
    return (l1 + 0.05) / (l2 + 0.05)


def apca_lc(fg: str, bg: str) -> float:
    def y(rgb: tuple[int, int, int]) -> float:
        r, g, b = [(c / 255.0) ** 2.4 for c in rgb]
        val = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        return val + (0.022 - val) ** 1.414 if val < 0.022 else val

    yt, yb = y(hex_to_rgb(fg)), y(hex_to_rgb(bg))
    if abs(yb - yt) < 0.0005:
        return 0.0
    if yb > yt:
        sapc = (yb**0.56 - yt**0.57) * 1.14
        return 0.0 if sapc < 0.1 else (sapc - 0.027) * 100.0
    sapc = (yb**0.65 - yt**0.62) * 1.14
    return 0.0 if sapc > -0.1 else (sapc + 0.027) * 100.0


def count_pattern(files: list[Path], pattern: str) -> tuple[int, dict[str, int]]:
    rx = re.compile(pattern)
    total = 0
    per_file: dict[str, int] = {}
    for f in files:
        if not f.exists():
            continue
        c = len(rx.findall(f.read_text(encoding="utf-8")))
        if c:
            per_file[f.name] = c
            total += c
    return total, per_file


def count_unellipsized_single_line(files: list[Path]) -> int:
    """Detect Text(...) blocks containing maxLines = 1 and softWrap = false without TextOverflow.Ellipsis."""
    hits = 0
    for f in files:
        if not f.exists():
            continue
        lines = f.read_text(encoding="utf-8").splitlines()
        for i, line in enumerate(lines):
            if "softWrap = false" in line:
                window = "\n".join(lines[max(0, i - 6) : min(len(lines), i + 6)])
                if "maxLines = 1" in window and "TextOverflow.Ellipsis" not in window:
                    hits += 1
    return hits


def parse_theme_tokens() -> dict[str, dict[str, str]]:
    text = THEME_FILE.read_text(encoding="utf-8")
    out: dict[str, dict[str, str]] = {}
    for block_name in ("LightUxjlTokens", "DarkUxjlTokens", "LiquidGlassUxjlTokens"):
        m = re.search(rf"val\s+{block_name}\s*=\s*UxjlTokens\((.*?)\n\)", text, re.S)
        if not m:
            continue
        body = m.group(1)
        tokens: dict[str, str] = {}
        for km in re.finditer(r"(\w+)\s*=\s*Color\(0x([0-9A-Fa-f]{8})\)", body):
            tokens[km.group(1)] = km.group(2).upper()
        out[block_name] = tokens
    return out


def check_wcag() -> tuple[bool, list[str]]:
    themes = parse_theme_tokens()
    all_ok = True
    lines: list[str] = []
    for name, tk in themes.items():
        canvas = "#" + tk["bgCanvas"][2:]
        surface = composite_argb(tk["bgSurface"], canvas)
        subtle = composite_argb(tk["bgSubtle"], canvas)
        bgs = [("Surface", surface), ("Canvas", canvas), ("Subtle", subtle)]
        is_dark = name == "DarkUxjlTokens"
        for fg_key in ("textPrimary", "textSecondary", "textMuted", "amber", "accent", "danger"):
            fg = "#" + tk[fg_key][2:]
            ratios = []
            for bg_name, bg_hex in bgs:
                r = wcag_ratio(fg, bg_hex)
                lc = apca_lc(fg, bg_hex)
                ok = r >= 4.5 and (not is_dark or abs(lc) >= 55.0)
                if not ok:
                    all_ok = False
                mark = "OK" if ok else "FAIL"
                ratios.append(f"{bg_name}:{r:.2f}:1/Lc{lc:+.1f}[{mark}]")
            lines.append(f"  {name}.{fg_key} ({fg}): " + " | ".join(ratios))
    return all_ok, lines


def main() -> int:
    print("=== Echo Gate A Static & Contrast Report ===")
    gradle_txt = BUILD_GRADLE.read_text(encoding="utf-8")
    signing_ok = 'signingConfig = signingConfigs.getByName("debug")' in gradle_txt
    print(f"[{'PASS' if signing_ok else 'FAIL'}] signingConfig debug preserved: {signing_ok}")

    locked_copy = [
        "透明水银",
        "拖动水银珠",
        "早年玩《明日之后》挖到水银，一直想把这种质感做进界面。",
        "透亮",
        "默认",
        "柔雾",
    ]
    all_ui_text = "\n".join(f.read_text(encoding="utf-8") for f in UI_FILES if f.exists())
    missing_copy = [c for c in locked_copy if c not in all_ui_text]
    print(f"[{'PASS' if not missing_copy else 'FAIL'}] Locked branding copy intact: missing={missing_copy}")

    metrics = [
        ("Half-sp magic sizes (.5.sp)", r"\b\d+\.5\.sp\b", UI_FILES),
        ("Hardcoded fontSize =", r"\bfontSize\s*=\s*\d+(?:\.\d+)?\.sp", UI_FILES),
        ("MaterialTheme.typography.* uses", r"MaterialTheme\.typography\.\w+", UI_FILES),
        ("RoundedCornerShape( in UI", r"RoundedCornerShape\(", UI_FILES),
        ("Hardcoded Color(0x in UI", r"Color\(0x[0-9A-Fa-f]{6,8}\)", UI_FILES),
        ("Raw Dialog( in UI", r"(?<![A-Za-z0-9_])Dialog\(", UI_FILES),
        ("Modifier.composed", r"Modifier\.composed\b", UI_FILES),
        ("Non-lifecycle collectAsState(", r"\.collectAsState\(", UI_FILES),
        ("Raw HapticFeedbackType.LongPress", r"HapticFeedbackType\.LongPress", UI_FILES),
    ]
    for label, pat, files in metrics:
        total, detail = count_pattern(files, pat)
        print(f"  {label}: {total} {detail if detail else ''}")

    unellip = count_unellipsized_single_line(UI_FILES)
    print(f"  Single-line softWrap=false without Ellipsis: {unellip}")

    wcag_ok, wcag_lines = check_wcag()
    print(f"[{'PASS' if wcag_ok else 'FAIL'}] WCAG 2.1 AA (>=4.5:1) & Dark APCA (|Lc|>=55):")
    for ln in wcag_lines:
        print(ln)

    glass_text = "\n".join(
        (SRC / "ui/theme" / fn).read_text(encoding="utf-8")
        for fn in ("EchoLiquidGlass.kt", "EchoMotionAndModals.kt", "EchoMercuryComponents.kt")
        if (SRC / "ui/theme" / fn).exists()
    )
    l3_hardcoded_r18 = "float r = 18.0;" in glass_text
    l3_g1_dark_edge = "drawRoundRect(" in glass_text
    l3_density_scale = "uniform float densityScale;" in glass_text
    l3_legibility_veil = "legibilityVeil" in glass_text
    l3_snapshot_haptics = "snapshotFlow { beadX.value to beadY.value }" in glass_text
    l3_bridge_rewind = "MERCURY_SPLIT_BRIDGE_AGSL" in glass_text
    print(f"  L3 DPI-scaled optics uniform: {l3_density_scale} (hardcoded r=18.0: {l3_hardcoded_r18})")
    print(f"  L3 Dynamic legibility veil: {l3_legibility_veil}")
    print(f"  L3 G2 drawOutline darkEdge (zero drawRoundRect): {not l3_g1_dark_edge}")
    print(f"  L3 120Hz snapshotFlow metaball haptics: {l3_snapshot_haptics}")
    print(f"  L3 MercurySplitBridge Path reuse: {l3_bridge_rewind}")
    theme_txt = THEME_FILE.read_text(encoding="utf-8")
    haptics_txt = (SRC / "ui/theme/EchoHaptics.kt").read_text(encoding="utf-8")
    dao_txt = (SRC / "data/NotificationDao.kt").read_text(encoding="utf-8")
    m1_static_local = "staticCompositionLocalOf" in theme_txt
    m1_haptic_cache = "primitiveSupportCache" in haptics_txt
    m1_long_press_const = "HapticFeedbackConstants.LONG_PRESS" in haptics_txt
    m1_empty_progress = count_pattern(UI_FILES, r"progressFlow\.collect\s*\{\s*\}")[0]
    m1_dual_dao = "fun observeRecent(" in dao_txt and "fun searchAll(" in dao_txt
    print(f"  M1 LocalUxjlTokens compositionLocalOf (zero static): {not m1_static_local}")
    print(f"  M1 Haptics primitiveSupportCache (zero LONG_PRESS): {m1_haptic_cache and not m1_long_press_const}")
    print(f"  M1 Empty progressFlow.collect stubs: {m1_empty_progress}")
    print(f"  M1 Dual-track NotificationDao (observeRecent + searchAll): {m1_dual_dao}")
    m2_composed_count = count_pattern(UI_FILES, r"=\s*composed\s*\{")[0]
    m2_modifier_nodes = "EchoGelPressNode" in glass_text and "echoProgressiveTopBlur" not in glass_text
    m2_baseline_prof = (ROOT / "app/src/main/baseline-prof.txt").exists() and "profileinstaller" in gradle_txt
    m2_immutable = "@Immutable" in theme_txt and "@Immutable" in (SRC / "ui/EchoViewModel.kt").read_text(encoding="utf-8")
    print(f"  M2 Zero `= composed {{` factories: {m2_composed_count == 0} (count={m2_composed_count})")
    print(f"  M2/M3.6 Native Modifier.Node (GelPress, dead TopBlur pruned): {m2_modifier_nodes}")
    print(f"  M2 Baseline Profile + profileinstaller: {m2_baseline_prof}")
    print(f"  M2 @Immutable Compose stability models: {m2_immutable}")
    m3_zero_hardcoded_fs = count_pattern(UI_FILES, r"\bfontSize\s*=\s*\d+(?:\.\d+)?\.sp")[0] == 0
    m3_agsl_bridge = "MERCURY_SPLIT_BRIDGE_AGSL" in glass_text and "ShaderBrush(" in glass_text
    m3_metaball_cache = "MetaballRenderCache" in glass_text
    print(f"  M3 Zero hardcoded fontSize= in UI: {m3_zero_hardcoded_fs}")
    print(f"  M3 AGSL SDF MercurySplitBridge: {m3_agsl_bridge}")
    print(f"  M3 MetaballRenderCache zero-idle-rebuild: {m3_metaball_cache}")
    m3_sys_fonts = sum(
        len(re.findall(r"FontFamily\.(Monospace|SansSerif|Serif|Cursive|Default)", p.read_text(encoding="utf-8")))
        for p in (Path(__file__).resolve().parent.parent / "app/src/main/java/top/uxjl/echo/ui").rglob("*.kt")
    )
    print(f"  M3 Zero system FontFamily fallback: {m3_sys_fonts == 0} (count={m3_sys_fonts})")
    hap_txt = (Path(__file__).resolve().parent.parent / "app/src/main/java/top/uxjl/echo/ui/theme/EchoHaptics.kt").read_text(encoding="utf-8")
    lg_txt = (Path(__file__).resolve().parent.parent / "app/src/main/java/top/uxjl/echo/ui/theme/EchoLiquidGlass.kt").read_text(encoding="utf-8")
    m35_hap = ("cachedVibrator" in hap_txt and "USAGE_TOUCH" in hap_txt and "Build.VERSION_CODES.S" in hap_txt)
    m35_optics = ("max(coord + float2(" in lg_txt and "sharedMercuryOpticsEffectCache" in lg_txt and "EchoCachedOutline" in lg_txt and "chromaticAberration = true" not in lg_txt and "role = Role.Switch" in lg_txt)
    m35_stale_ver = sum(
        1 for p in (Path(__file__).resolve().parent.parent / "app/src/main/java").rglob("*.kt")
        if ("26.12.57" in p.read_text(encoding="utf-8") or "261258L" in p.read_text(encoding="utf-8"))
    )
    print(f"  M3.5 Haptics cache + USAGE_TOUCH + API 31 guard: {m35_hap}")
    print(f"  M3.5 Optics UV clamp + shared cache + Switch tuning/a11y: {m35_optics}")
    print(f"  M3.5 Zero stale 26.12.57 version refs: {m35_stale_ver == 0} (count={m35_stale_ver})")
    root_dir = Path(__file__).resolve().parent.parent
    db_txt = (root_dir / "app/src/main/java/top/uxjl/echo/data/NotiDatabase.kt").read_text(encoding="utf-8")
    dao_txt = (root_dir / "app/src/main/java/top/uxjl/echo/data/NotificationDao.kt").read_text(encoding="utf-8")
    vm_txt = (root_dir / "app/src/main/java/top/uxjl/echo/ui/EchoViewModel.kt").read_text(encoding="utf-8")
    m35_data = (
        "version = 10" in db_txt and "MIGRATION_9_10" in db_txt and "NotificationFtsEntity" in db_txt
        and "searchFts(" in dao_txt and "getExportPageKeyset(" in dao_txt and "OFFSET :offset" not in dao_txt
        and "currentMonthStartMs()" in vm_txt and "coerceAtMost(10_000)" not in vm_txt
    )
    print(f"  M3.6 Room v10 FTS4 + CJK LIKE route + 10 indices + Keyset: {m35_data}")

    if "--strict-l0-l1" in sys.argv or "--strict-all" in sys.argv:
        failures = []
        if not signing_ok:
            failures.append("signingConfig")
        if missing_copy:
            failures.append(f"locked_copy:{missing_copy}")
        if not wcag_ok:
            failures.append("wcag_apca")
        if count_pattern(UI_FILES, r"\b\d+\.5\.sp\b")[0] > 0:
            failures.append("half_sp")
        if count_pattern(UI_FILES, r"\.collectAsState\(")[0] > 0:
            failures.append("collectAsState")
        if unellip > 0:
            failures.append("unellipsized_single_line")
        if "--strict-all" in sys.argv:
            if count_pattern(UI_FILES, r"RoundedCornerShape\(")[0] > 0:
                failures.append("rounded_corner_shape")
            if count_pattern(UI_FILES, r"(?<![A-Za-z0-9_])Dialog\(")[0] > 0:
                failures.append("raw_dialog")
            if count_pattern(UI_FILES, r"HapticFeedbackType\.LongPress")[0] > 0:
                failures.append("raw_longpress_haptic")
            if l3_hardcoded_r18 or not l3_density_scale:
                failures.append("l3_dpi_scale")
            if not l3_legibility_veil:
                failures.append("l3_legibility_veil")
            if l3_g1_dark_edge:
                failures.append("l3_g1_dark_edge")
            if not l3_snapshot_haptics:
                failures.append("l3_metaball_snapshot_haptics")
            if not l3_bridge_rewind:
                failures.append("l3_bridge_rewind")
            if m1_static_local:
                failures.append("m1_static_composition_local")
            if not m1_haptic_cache or m1_long_press_const:
                failures.append("m1_haptics_cache_or_longpress")
            if m1_empty_progress > 0:
                failures.append("m1_empty_progress_flow")
            if not m1_dual_dao:
                failures.append("m1_dual_track_dao")
            if m2_composed_count > 0:
                failures.append("m2_composed_remaining")
            if not m2_modifier_nodes:
                failures.append("m2_modifier_nodes")
            if not m2_baseline_prof:
                failures.append("m2_baseline_prof")
            if not m2_immutable:
                failures.append("m2_immutable")
            if not m3_zero_hardcoded_fs:
                failures.append("m3_hardcoded_font_size")
            if not m3_agsl_bridge:
                failures.append("m3_agsl_bridge")
            if not m3_metaball_cache:
                failures.append("m3_metaball_cache")
            if m3_sys_fonts > 0:
                failures.append("m3_no_system_font_family")
            if not m35_hap:
                failures.append("m35_haptics_hardening")
            if not m35_optics:
                failures.append("m35_optics_and_switch")
            if m35_stale_ver > 0:
                failures.append("m35_stale_version_refs")
            if not m35_data:
                failures.append("m35_room_fts4_keyset")
        if failures:
            print(f"\nGATE A FAILED: {failures}")
            return 1
        mode = "ALL (L0+L1+L2+L3)" if "--strict-all" in sys.argv else "L0+L1"
        print(f"\nGATE A ({mode}) PASSED!")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
