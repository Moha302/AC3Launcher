#!/usr/bin/env python3
"""
Fail-fast patch script for AC3Launcher overlay on top of GameNative.

Applies:
1. AC3HomeActivity.kt copied into app/src/main/java/app/gamenative/
2. 77742.jpg copied to res/drawable-nodpi/ac3_banner.jpg and generated for every ic_launcher* stem
3. Adaptive icon XMLs removed so Android 8+ shows 77742.jpg directly
4. app_name rebranded to "AC3 Launcher" across strings.xml files
5. AndroidManifest.xml updated: AC3HomeActivity is the sole MAIN/LAUNCHER (landscape)
6. MainActivity.kt patched: onEndProcess returns to AC3HomeActivity instead of killing the task

Every critical patch asserts that its target matched and exits non-zero if anything fails.
"""
import glob
import os
import re
import shutil
import sys
from pathlib import Path
from PIL import Image


def fail(msg: str) -> None:
    print(f"ERROR: {msg}", file=sys.stderr)
    sys.exit(1)


def copy_icons_and_banner(repo_root: Path, upstream: Path) -> None:
    logo_path = repo_root / "77742.jpg"
    if not logo_path.is_file():
        fail(f"Missing required logo file: {logo_path}")

    res_dir = upstream / "app" / "src" / "main" / "res"
    if not res_dir.is_dir():
        fail(f"Missing Android res dir: {res_dir}")

    drawable_dir = res_dir / "drawable-nodpi"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(logo_path, drawable_dir / "ac3_banner.jpg")
    print("OK: copied ac3_banner.jpg")

    icon_stems = {"ic_launcher", "ic_launcher_round", "ic_launcher_alt"}
    for p in glob.glob(str(upstream / "app" / "src" / "*" / "res" / "mipmap*" / "ic_launcher*.*")):
        stem = Path(p).stem
        if stem not in ("ic_launcher_background", "ic_launcher_foreground", "ic_launcher_monochrome"):
            icon_stems.add(stem)
    print(f"OK: discovered icon stems: {sorted(icon_stems)}")

    removed_xml = 0
    for xml_path in glob.glob(str(upstream / "app" / "src" / "*" / "res" / "mipmap-anydpi*" / "ic_launcher*.xml")):
        os.remove(xml_path)
        removed_xml += 1
        print(f"OK: removed adaptive icon XML: {xml_path}")
    if removed_xml == 0:
        print("WARN: no mipmap-anydpi ic_launcher*.xml files found to remove")

    img = Image.open(logo_path).convert("RGBA")
    w, h = img.size
    side = min(w, h)
    sq = img.crop(((w - side) // 2, (h - side) // 2, (w + side) // 2, (h + side) // 2))

    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, px in sizes.items():
        d = res_dir / folder
        d.mkdir(parents=True, exist_ok=True)
        resized = sq.resize((px, px), Image.Resampling.LANCZOS)
        for existing in glob.glob(str(d / "ic_launcher*.*")):
            if existing.endswith((".webp", ".png")):
                os.remove(existing)
        for stem in sorted(icon_stems):
            resized.save(d / f"{stem}.png", "PNG")
    print("OK: generated launcher PNG icons across all densities")


def rebrand_app_name(upstream: Path) -> None:
    count = 0
    for path in glob.glob(str(upstream / "app" / "src" / "**" / "values*" / "strings.xml"), recursive=True):
        with open(path, "r", encoding="utf-8") as f:
            text = f.read()
        new_text, n = re.subn(
            r'(<string\s+name="app_name"[^>]*>).*?(</string>)',
            r"\1AC3 Launcher\2",
            text,
            flags=re.DOTALL,
        )
        if n > 0:
            with open(path, "w", encoding="utf-8") as f:
                f.write(new_text)
            count += n
    if count == 0:
        fail('Did not find any <string name="app_name"> entry to replace')
    print(f"OK: updated app_name ({count} occurrences)")


def copy_overlay_sources(repo_root: Path, upstream: Path) -> None:
    src = repo_root / "overlay" / "AC3HomeActivity.kt"
    if not src.is_file():
        fail(f"Missing overlay source file: {src}")
    dst_dir = upstream / "app" / "src" / "main" / "java" / "app" / "gamenative"
    dst_dir.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(src, dst_dir / "AC3HomeActivity.kt")
    print("OK: copied AC3HomeActivity.kt")


def patch_manifest(upstream: Path) -> None:
    manifest_path = upstream / "app" / "src" / "main" / "AndroidManifest.xml"
    if not manifest_path.is_file():
        fail(f"Missing AndroidManifest.xml: {manifest_path}")

    text = manifest_path.read_text(encoding="utf-8")
    removed = 0

    def strip_launcher(m: re.Match) -> str:
        nonlocal removed
        block = m.group(0)
        if "android.intent.category.LAUNCHER" in block:
            removed += 1
            return ""
        return block

    new_text = re.sub(r"<intent-filter\b[^>]*>.*?</intent-filter>", strip_launcher, text, flags=re.DOTALL)
    if removed == 0:
        fail("Could not find existing android.intent.category.LAUNCHER intent-filter in AndroidManifest.xml")

    if "</application>" not in new_text:
        fail("</application> tag missing from AndroidManifest.xml")

    ac3_activity = """
        <activity
            android:name="app.gamenative.AC3HomeActivity"
            android:exported="true"
            android:label="AC3 Launcher"
            android:launchMode="singleTask"
            android:screenOrientation="sensorLandscape"
            android:theme="@android:style/Theme.Material.NoActionBar">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>"""

    new_text = new_text.replace("</application>", ac3_activity, 1)
    if "android.permission.MANAGE_EXTERNAL_STORAGE" not in new_text:
        new_text = new_text.replace(
            "<application",
            '    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />\n    <application',
            1,
        )
        print("OK: added MANAGE_EXTERNAL_STORAGE permission to AndroidManifest.xml")

    modern_manifest = upstream / "app" / "src" / "modern" / "AndroidManifest.xml"
    if modern_manifest.is_file():
        m_text = modern_manifest.read_text(encoding="utf-8")
        m_new = re.sub(
            r'<uses-permission[^>]*android\.permission\.MANAGE_EXTERNAL_STORAGE[^>]*tools:node="remove"[^>]*/>',
            "",
            m_text,
        )
        if m_new != m_text:
            modern_manifest.write_text(m_new, encoding="utf-8")
            print("OK: removed MANAGE_EXTERNAL_STORAGE tools:node=remove from modern/AndroidManifest.xml")
    manifest_path.write_text(new_text, encoding="utf-8")
    print(f"OK: patched AndroidManifest.xml (removed {removed} old LAUNCHER filter(s), added AC3HomeActivity)")


def patch_main_activity_exit(upstream: Path) -> None:
    main_kt = upstream / "app" / "src" / "main" / "java" / "app" / "gamenative" / "MainActivity.kt"
    if not main_kt.is_file():
        fail(f"Missing MainActivity.kt: {main_kt}")

    text = main_kt.read_text(encoding="utf-8")

    pattern = re.compile(
        r"(onEndProcess\s*:\s*\(\s*AndroidEvent\.EndProcess\s*\)\s*->\s*Unit\s*=\s*\{\s*)finishAndRemoveTask\(\)(\s*\})",
        re.DOTALL,
    )
    replacement = (
        r"\1"
        r"startActivity(android.content.Intent(this, AC3HomeActivity::class.java).apply { "
        r"addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP) "
        r"}); finish()"
        r"\2"
    )
    new_text, n = pattern.subn(replacement, text, count=1)
    if n != 1:
        fail(
            "Failed to patch onEndProcess in MainActivity.kt "
            f"(expected 1 match, found {n}). Upstream GameNative source may differ."
        )

    main_kt.write_text(new_text, encoding="utf-8")
    print("OK: patched MainActivity.kt onEndProcess to return to AC3HomeActivity")


def main() -> None:
    if len(sys.argv) != 3:
        fail("Usage: patch_gamenative.py <repo_root> <upstream_dir>")
    repo_root = Path(sys.argv[1]).resolve()
    upstream = Path(sys.argv[2]).resolve()
    if not upstream.is_dir():
        fail(f"Upstream dir does not exist: {upstream}")

    copy_icons_and_banner(repo_root, upstream)
    rebrand_app_name(upstream)
    copy_overlay_sources(repo_root, upstream)
    patch_manifest(upstream)
    patch_main_activity_exit(upstream)
    print("ALL PATCHES APPLIED SUCCESSFULLY")


if __name__ == "__main__":
    main()
