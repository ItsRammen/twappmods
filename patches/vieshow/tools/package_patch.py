#!/usr/bin/env python3
"""Package compiled Vie Show Kotlin classes and their translation recipe as a Morphe bundle."""

import argparse
from html import escape
import re
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

MANIFEST = """Manifest-Version: 1.0
Name: Vie Show English
Version: 0.13.34
Description: English booking UI for Vie Show 1.0.5 ARM64
Patcher-Version: 2.7.0

"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("classes", type=Path)
    parser.add_argument("recipes", type=Path, help="Directory with all three language and movie title recipes")
    parser.add_argument("output", type=Path)
    parser.add_argument("--r8", required=True, type=Path, help="Google R8 JAR containing D8")
    parser.add_argument("--classpath", required=True, type=Path, help="Morphe Desktop JAR")
    parser.add_argument("--extension", required=True, type=Path, help="Compiled in-app language settings DEX")
    args = parser.parse_args()
    if not (args.classes / "vieshow/english/VieShowEnglishKt.class").is_file():
        parser.error("the compiled patch classes are missing")
    classes = sorted(args.classes.rglob("*.class"))

    with TemporaryDirectory() as directory:
        dex_directory = Path(directory)
        subprocess.run(
            ["java", "-cp", str(args.r8), "com.android.tools.r8.D8",
             "--release", "--min-api", "26", "--classpath", str(args.classpath),
             "--output", str(dex_directory), *map(str, classes)],
            check=True,
        )
        dex_files = sorted(dex_directory.glob("classes*.dex"))
        if not dex_files:
            parser.error("D8 did not produce Android bytecode")
        write_bundle(args, dex_files)


def legal_page(assets, document):
    style = (assets / "legal-document.css").read_text()
    english = (assets / f"legal-{document}-en.txt").read_text().strip()
    chinese = (assets / f"legal-{document}-zh-TW.txt").read_text()
    paragraphs = []
    for block in english.split("\n\n"):
        heading, separator, rest = block.partition("\n")
        if separator and re.match(r"^\d+\. ", heading):
            paragraphs.append(f"<h2>{escape(heading)}</h2><p>{escape(rest)}</p>")
        else:
            paragraphs.append(f"<p>{escape(block).replace(chr(10), '<br>')}</p>")
    link = '<a href="https://www.vscinemas.com.tw/ishow/index.aspx">{}</a>'
    english_link = link.format("Open iShow Benefits") if document == "guarantee" else ""
    chinese_link = link.format("開啟 iShow 會員優惠") if document == "guarantee" else ""
    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'">
<style>{style}</style>
</head>
<body>
<input class="visually-hidden" type="radio" name="document-language" id="english" checked>
<input class="visually-hidden" type="radio" name="document-language" id="chinese">
<div class="language-picker">
  <label for="english">English</label>
  <label for="chinese" lang="zh-Hant">繁體中文</label>
</div>
<main>
  <section class="english">
    <p class="notice">English translation for reference. The original Chinese text prevails.</p>
    <article>{"".join(paragraphs)}{english_link}</article>
  </section>
  <section class="chinese" lang="zh-Hant">
    <p class="notice">中文原文為準。</p>
    <article><p>{escape(chinese)}</p>{chinese_link}</article>
  </section>
</main>
</body>
</html>
"""


def write_bundle(args, dex_files):
    assets = Path(__file__).resolve().parents[1] / "assets"
    with ZipFile(args.output, "w", compression=ZIP_DEFLATED) as bundle:
        bundle.writestr("META-INF/MANIFEST.MF", MANIFEST.replace("\n", "\r\n"))
        for path in sorted(args.classes.rglob("*")):
            if path.is_file():
                bundle.writestr(path.relative_to(args.classes).as_posix(), path.read_bytes())
        for name in ("translation", "traditional", "combined"):
            path = args.recipes / f"{name}.recipe"
            bundle.write(path, f"vieshow/english/{path.name}")
        bundle.write(args.extension, "vieshow/english/language-settings.mpe")
        for name in (
            "vieshow_unrated.png", "vieshow_rating_g.png", "vieshow_rating_p.png",
            "vieshow_rating_pg12.png", "vieshow_rating_pg15.png", "vieshow_rating_r.png",
            "vieshow-web-english.js", "benefits-prices.tsv",
        ):
            bundle.write(assets / name, f"vieshow/english/{name}")
        for document in ("guarantee", "privacy"):
            bundle.writestr(f"vieshow/english/legal-{document}.html", legal_page(assets, document))
        for path in dex_files:
            bundle.write(path, path.name)


if __name__ == "__main__":
    main()
