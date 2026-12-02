#!/usr/bin/env python3
"""Prepare a Morphe source for a GitHub Release without contacting GitHub."""

import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import re
from shutil import copyfile
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
START = "<!-- MORPHE_SOURCE_START -->"
END = "<!-- MORPHE_SOURCE_END -->"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("repository", help="GitHub owner/repo")
    parser.add_argument("asset", type=Path, help="Built patches-VERSION.mpp release asset")
    parser.add_argument("notes", type=Path, help="Markdown release notes")
    parser.add_argument("--repository-asset", action="store_true", help="Store the bundle in the tagged repository tree")
    args = parser.parse_args()

    if not re.fullmatch(r"[A-Za-z0-9-]+/[A-Za-z0-9_.-]+", args.repository):
        parser.error("Supply the GitHub repository as owner/repo.")
    with ZipFile(args.asset) as bundle:
        manifest = bundle.read("META-INF/MANIFEST.MF").decode("utf-8")
    match = re.search(r"^Version: (\d+\.\d+\.\d+)\r?$", manifest, re.MULTILINE)
    if not match or args.asset.name != f"patches-{match[1]}.mpp":
        parser.error("The asset filename must match its stable MPP manifest version.")
    description = args.notes.read_text(encoding="utf-8").strip()
    if not description:
        parser.error("Release notes must contain text.")

    version = f"v{match[1]}"
    repo_url = f"https://github.com/{args.repository}"
    release_url = f"{repo_url}/releases/tag/{version}"
    download_url = f"{repo_url}/releases/download/{version}/{args.asset.name}"
    if args.repository_asset:
        relative_asset = Path("releases") / args.asset.name
        bundled_asset = ROOT / relative_asset
        bundled_asset.parent.mkdir(exist_ok=True)
        if not bundled_asset.exists() or not args.asset.samefile(bundled_asset):
            copyfile(args.asset, bundled_asset)
        download_url = f"https://raw.githubusercontent.com/{args.repository}/refs/tags/{version}/{relative_asset.as_posix()}"
    metadata = {
        "version": version,
        "created_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S"),
        "description": description,
        "download_url": download_url,
        "page_url": release_url,
    }
    readme = ROOT / "README.md"
    text = readme.read_text(encoding="utf-8")
    if text.count(START) != 1 or text.count(END) != 1:
        parser.error("The README needs one Morphe source block.")
    before, suffix = text.split(START)
    _, after = suffix.split(END)
    source_link = f"https://morphe.software/add-source?github={args.repository}"
    source_block = f"{START}\n[**Add to Morphe**]({source_link}) · [GitHub Releases]({repo_url}/releases)\n{END}"
    readme.write_text(before + source_block + after, encoding="utf-8")
    (ROOT / "patches-bundle.json").write_text(
        json.dumps(metadata, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"{version} · {release_url}")


if __name__ == "__main__":
    main()
