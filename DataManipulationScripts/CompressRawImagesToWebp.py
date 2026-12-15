#!/usr/bin/env python3
"""
Compresses raw images from /Volumes/DATA into /Volumes/DATA/compressed as 90% quality WebP.

Mapping:
  /Volumes/DATA/rawArtistCover -> /Volumes/DATA/compressed/artistCover
  /Volumes/DATA/rwaGenreCover  -> /Volumes/DATA/compressed/genreCover
  /Volumes/DATA/rawSongPoster  -> /Volumes/DATA/compressed/songCover

Features:
  - Resumable: skips files whose target .webp already exists and is non-empty.
  - Atomic writes: encodes to .part then renames to .webp.
  - Parallel: uses ThreadPoolExecutor with cwebp (fallback to ffmpeg).
  - Ignores macOS metadata files (._*, .DS_Store) and *.part.
  - Writes a CSV report of any failed/non-image files to <output_root>/compression_report.csv.
"""

from __future__ import annotations

import argparse
import csv
import os
import shutil
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

DEFAULT_DATA_ROOT = Path("/Volumes/DATA")
DEFAULT_OUTPUT_ROOT = DEFAULT_DATA_ROOT / "compressed"

FOLDER_MAPPING: list[tuple[str, str]] = [
    ("rawArtistCover", "artistCover"),
    ("rwaGenreCover", "genreCover"),
    ("rawSongPoster", "songCover"),
]

IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp", ".bmp", ".tif", ".tiff", ".gif", ".avif"}


def is_ignored(name: str) -> bool:
    return name.startswith("._") or name == ".DS_Store" or name.endswith(".part")


def compress_one(src: Path, dst: Path, quality: int) -> tuple[str, int, int, str]:
    """
    Returns (status, src_bytes, dst_bytes, error_message)
    status is one of: 'skipped', 'converted', 'failed'
    """
    try:
        src_size = src.stat().st_size
    except OSError as e:
        return ("failed", 0, 0, f"stat failed: {e}")

    if dst.exists():
        try:
            dst_size = dst.stat().st_size
            if dst_size > 0:
                return ("skipped", src_size, dst_size, "")
        except OSError:
            pass

    dst.parent.mkdir(parents=True, exist_ok=True)
    tmp = dst.with_name(dst.name + ".part")

    # Try cwebp first (fast, native WebP encoder)
    cmd = ["cwebp", "-q", str(quality), "-m", "4", "-quiet", str(src), "-o", str(tmp)]
    proc = subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, text=True)

    if proc.returncode != 0 or not tmp.exists() or tmp.stat().st_size == 0:
        # Fallback to ffmpeg (handles GIF, BMP, AVIF, unusual JPEGs/PNGs)
        if tmp.exists():
            tmp.unlink(missing_ok=True)
        ff_cmd = [
            "ffmpeg", "-y", "-loglevel", "error",
            "-i", str(src),
            "-frames:v", "1",
            "-c:v", "libwebp",
            "-quality", str(quality),
            str(tmp),
        ]
        ff_proc = subprocess.run(ff_cmd, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, text=True)
        if ff_proc.returncode != 0 or not tmp.exists() or tmp.stat().st_size == 0:
            tmp.unlink(missing_ok=True)
            err = (ff_proc.stderr or proc.stderr or "unknown error").strip().splitlines()
            return ("failed", src_size, 0, err[-1] if err else "conversion failed")

    try:
        dst_size = tmp.stat().st_size
        os.replace(tmp, dst)
        return ("converted", src_size, dst_size, "")
    except OSError as e:
        tmp.unlink(missing_ok=True)
        return ("failed", src_size, 0, f"rename failed: {e}")


def collect_tasks(src_root: Path, dst_root: Path) -> list[tuple[Path, Path]]:
    tasks: list[tuple[Path, Path]] = []
    if not src_root.exists():
        print(f"[WARN] Source folder missing: {src_root}", file=sys.stderr)
        return tasks

    for root, dirs, files in os.walk(src_root):
        dirs[:] = [d for d in dirs if not is_ignored(d)]
        root_path = Path(root)
        rel_dir = root_path.relative_to(src_root)
        for fname in files:
            if is_ignored(fname):
                continue
            src_file = root_path / fname
            if src_file.suffix.lower() not in IMAGE_EXTENSIONS:
                continue
            dst_file = dst_root / rel_dir / (src_file.stem + ".webp")
            tasks.append((src_file, dst_file))
    return tasks


def format_bytes(n: int) -> str:
    value = float(n)
    for unit in ("B", "KB", "MB", "GB", "TB"):
        if value < 1024 or unit == "TB":
            return f"{value:.2f} {unit}"
        value /= 1024
    return f"{n} B"


def main() -> int:
    parser = argparse.ArgumentParser(description="Compress raw Kyoku images to 90% quality WebP.")
    parser.add_argument("--data-root", type=Path, default=DEFAULT_DATA_ROOT)
    parser.add_argument("--output-root", type=Path, default=DEFAULT_OUTPUT_ROOT)
    parser.add_argument("--quality", type=int, default=90)
    parser.add_argument("--workers", type=int, default=max(4, os.cpu_count() or 8))
    args = parser.parse_args()

    if not shutil.which("cwebp"):
        print("[ERROR] cwebp not found in PATH", file=sys.stderr)
        return 1

    args.output_root.mkdir(parents=True, exist_ok=True)
    report_path = args.output_root / "compression_report.csv"

    start_all = time.time()
    failures: list[tuple[str, str, str]] = []
    grand_converted = 0
    grand_skipped = 0
    grand_failed = 0
    grand_src_bytes = 0
    grand_dst_bytes = 0

    for src_name, dst_name in FOLDER_MAPPING:
        src_dir = args.data_root / src_name
        dst_dir = args.output_root / dst_name
        print(f"\n[SCAN] {src_dir} -> {dst_dir}", flush=True)
        tasks = collect_tasks(src_dir, dst_dir)
        total = len(tasks)
        print(f"[INFO] Found {total} images in {src_name}", flush=True)
        if total == 0:
            continue

        converted = 0
        skipped = 0
        failed = 0
        src_bytes = 0
        dst_bytes = 0
        t0 = time.time()

        with ThreadPoolExecutor(max_workers=args.workers) as pool:
            future_map = {
                pool.submit(compress_one, src, dst, args.quality): (src, dst)
                for src, dst in tasks
            }
            done_count = 0
            for fut in as_completed(future_map):
                src, _ = future_map[fut]
                status, s_sz, d_sz, err = fut.result()
                done_count += 1
                src_bytes += s_sz
                dst_bytes += d_sz
                if status == "converted":
                    converted += 1
                elif status == "skipped":
                    skipped += 1
                else:
                    failed += 1
                    failures.append((src_name, str(src), err))

                if done_count % 1000 == 0 or done_count == total:
                    elapsed = time.time() - t0
                    rate = done_count / elapsed if elapsed > 0 else 0
                    print(
                        f"  [{dst_name}] {done_count}/{total} "
                        f"(converted={converted}, skipped={skipped}, failed={failed}, {rate:.0f} img/s)",
                        flush=True,
                    )

        grand_converted += converted
        grand_skipped += skipped
        grand_failed += failed
        grand_src_bytes += src_bytes
        grand_dst_bytes += dst_bytes

    with report_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["folder", "source_path", "error"])
        writer.writerows(failures)

    elapsed_all = time.time() - start_all
    saved_pct = (1.0 - (grand_dst_bytes / grand_src_bytes)) * 100 if grand_src_bytes > 0 else 0.0
    print("\n================================================")
    print("Compression Complete")
    print(f"  Converted : {grand_converted}")
    print(f"  Skipped   : {grand_skipped}")
    print(f"  Failed    : {grand_failed}")
    print(f"  Raw size  : {format_bytes(grand_src_bytes)}")
    print(f"  WebP size : {format_bytes(grand_dst_bytes)} ({saved_pct:.1f}% smaller)")
    print(f"  Elapsed   : {elapsed_all:.1f}s")
    print(f"  Report    : {report_path}")
    print("================================================")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
