#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""migrate_ns0_history.py -- NeoSpeedZero history archives, v3 sharded -> v4 dated.

    old: <root>/historical_records/<id[:2]>/<uuid>.dat          (gzip NBT)
    new: <root>/historical_records_v4/uuuu/MM/dd/<uuid>.nbt.gz  (identical bytes)

Only the *path* changes; the payload is never touched. The date bucket is the
file's mtime rendered in UTC -- the same clock the mod uses in
RecordManager#formatUtcDate. This tool probes, it does not guess: dry-run by
default, --apply to act, and an existing target is never overwritten.

    python3 migrate_ns0_history.py --root /srv/mc/world/neospeedzero
    python3 migrate_ns0_history.py --root /srv/mc/world/neospeedzero --apply

Exit codes: 0 = clean, 1 = anomalies reported, 2 = usage/environment error.
"""

import argparse
import errno
import json
import os
import re
import shutil
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

UUID_RE = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

OLD_DIR = "historical_records"
NEW_DIR = "historical_records_v4"
OLD_SUFFIX = ".dat"
NEW_SUFFIX = ".nbt.gz"
UNKNOWN_BUCKET = "unknown"

DEGENERATE_SPAN = 120.0   # a wholesale copy squashes every mtime into a few seconds
FUTURE_SLACK = 86400.0    # tolerated clock skew before we complain


def parse_args(argv):
    p = argparse.ArgumentParser(
        description="Migrate NeoSpeedZero history archives from the sharded layout "
                    "to the dated layout. Dry-run unless --apply is given.")
    p.add_argument("--root", default=".",
                   help="directory holding both %s/ and %s/ (default: .)" % (OLD_DIR, NEW_DIR))
    p.add_argument("--old-dir", default=OLD_DIR)
    p.add_argument("--new-dir", default=NEW_DIR)
    p.add_argument("--apply", action="store_true", help="actually move files (default: dry-run)")
    p.add_argument("--copy", action="store_true", help="copy instead of move; keep originals")
    p.add_argument("--unknown-bucket", default=UNKNOWN_BUCKET,
                   help="bucket used when mtime cannot be trusted (default: %r)" % UNKNOWN_BUCKET)
    p.add_argument("--strict", action="store_true",
                   help="abort on anomalies instead of bucketing to 'unknown'")
    p.add_argument("--allow-future-mtime", action="store_true")
    p.add_argument("--prune-empty-dirs", action="store_true",
                   help="remove empty directories left in the old tree after --apply")
    p.add_argument("--limit", type=int, default=0, help="act on at most N files")
    p.add_argument("--json", action="store_true", help="emit a JSON report")
    return p.parse_args(argv)


def utc_day(ts):
    return datetime.fromtimestamp(ts, tz=timezone.utc).strftime("%Y/%m/%d")


def scan_old(old_root, suffix):
    """(uuid, path, mtime) for every archive file under old_root, recursively."""
    records = []
    for path in sorted(old_root.rglob("*" + suffix)):
        if path.is_file():
            stem = path.name[: -len(suffix)]
            records.append((stem, path, path.stat().st_mtime))
    return records


def scan_new_uuids(new_root):
    """uuid -> path for everything already present in the new tree.

    This is the idempotency index. It is keyed by UUID, not by path, so a second
    run still skips a file whose mtime drifted after a --copy.
    """
    seen = {}
    if not new_root.is_dir():
        return seen
    for path in new_root.rglob("*"):
        if path.is_file():
            stem = path.name.split(".", 1)[0]
            if UUID_RE.match(stem) and stem not in seen:
                seen[stem] = path
    return seen


def assess_mtimes(mtimes):
    """Return (trusted, reason). Refuse to invent a date when the mtimes lie."""
    n = len(mtimes)
    if n < 2:
        return True, ""
    span = max(mtimes) - min(mtimes)
    if n >= 10 and span <= DEGENERATE_SPAN:
        return False, ("all %d files have mtime within %.0f s of each other; the tree was "
                       "probably copied wholesale, so mtime is not the archive time" % (n, span))
    return True, ""


def move_atomic(src, dst):
    """Atomic within one filesystem; copy-then-rename across devices."""
    if dst.exists():
        raise FileExistsError(str(dst))
    try:
        os.replace(src, dst)          # rename(2) / MoveFileEx: atomic
        return "atomic"
    except OSError as exc:
        if exc.errno != errno.EXDEV:
            raise
    tmp = dst.with_name(dst.name + ".migrating")
    try:
        shutil.copy2(src, tmp)        # copy2 preserves mtime
        os.replace(tmp, dst)          # atomic within the target filesystem
    except BaseException:
        try:
            tmp.unlink()
        except OSError:
            pass
        raise
    src.unlink()
    return "cross-device"


def copy_atomic(src, dst):
    if dst.exists():
        raise FileExistsError(str(dst))
    tmp = dst.with_name(dst.name + ".migrating")
    try:
        shutil.copy2(src, tmp)
        os.replace(tmp, dst)
    except BaseException:
        try:
            tmp.unlink()
        except OSError:
            pass
        raise
    return "copy"


def prune_empty(root):
    removed = 0
    for path in sorted(root.rglob("*"), key=lambda p: len(p.parts), reverse=True):
        if path.is_dir():
            try:
                path.rmdir()
                removed += 1
            except OSError:
                pass
    return removed


def main(argv=None):
    args = parse_args(argv)
    root = Path(args.root).expanduser().resolve()
    old_root = root / args.old_dir
    new_root = root / args.new_dir

    if not old_root.is_dir():
        print("error: %s is not a directory" % old_root, file=sys.stderr)
        return 2

    records = scan_old(old_root, OLD_SUFFIX)
    seen = scan_new_uuids(new_root)
    trusted, why = assess_mtimes([m for _, _, m in records])

    if not trusted:
        if args.strict:
            print("error: %s" % why, file=sys.stderr)
            return 2
        print("warning: %s" % why, file=sys.stderr)
        print("warning: those records go to %r instead of a date bucket" % args.unknown_bucket,
              file=sys.stderr)

    now = time.time()
    plan, skipped, future = [], [], []
    for uuid, path, mtime in records:
        if not UUID_RE.match(uuid):
            skipped.append({"reason": "bad-name", "path": str(path)})
            continue
        if uuid in seen:
            skipped.append({"reason": "already-present", "path": str(path),
                            "target": str(seen[uuid])})
            continue
        if mtime > now + FUTURE_SLACK and not args.allow_future_mtime:
            future.append(str(path))
        bucket = utc_day(mtime) if trusted else args.unknown_bucket
        dst = new_root / bucket / (uuid + NEW_SUFFIX)
        plan.append({"uuid": uuid, "src": str(path), "dst": str(dst), "mtime": mtime})

    if args.limit > 0:
        plan = plan[: args.limit]

    done, errors = 0, []
    for item in plan:
        if not args.apply:
            continue
        try:
            dst = Path(item["dst"])
            dst.parent.mkdir(parents=True, exist_ok=True)
            mover = copy_atomic if args.copy else move_atomic
            item["how"] = mover(Path(item["src"]), dst)
            done += 1
        except Exception as exc:                      # keep going, report at the end
            errors.append({"src": item["src"], "dst": item["dst"], "error": repr(exc)})

    pruned = 0
    if args.apply and args.prune_empty_dirs:
        pruned = prune_empty(old_root)

    report = {
        "root": str(root),
        "old": str(old_root),
        "new": str(new_root),
        "mode": "apply" if args.apply else "dry-run",
        "verb": "copy" if args.copy else "move",
        "mtime_trusted": trusted,
        "mtime_warning": why,
        "found": len(records),
        "planned": len(plan),
        "done": done,
        "skipped": skipped,
        "future_mtime": future,
        "errors": errors,
        "pruned_empty_dirs": pruned,
    }

    if args.json:
        print(json.dumps(report, ensure_ascii=False, indent=2))
    else:
        print("root      : %s" % root)
        print("layout    : %s -> %s" % (old_root.name, new_root.name))
        print("mode      : %s (%s)" % (report["mode"], report["verb"]))
        print("found     : %d" % len(records))
        print("planned   : %d" % len(plan))
        if args.apply:
            print("done      : %d" % done)
        if pruned:
            print("pruned    : %d empty dir(s)" % pruned)
        if skipped:
            by_reason = {}
            for s in skipped:
                by_reason[s["reason"]] = by_reason.get(s["reason"], 0) + 1
            print("skipped   : " + ", ".join("%s=%d" % kv for kv in sorted(by_reason.items())))
        if future:
            print("warning   : %d file(s) carry an mtime in the future (clock skew?)" % len(future))
        if errors:
            print("errors    : %d" % len(errors), file=sys.stderr)
            for e in errors[:10]:
                print("  %s: %s" % (e["src"], e["error"]), file=sys.stderr)
        if not args.apply:
            print("\n(dry-run: nothing was touched; re-run with --apply)")
            for item in plan[:10]:
                print("  %s\n    -> %s" % (item["src"], item["dst"]))
            if len(plan) > 10:
                print("  ... and %d more" % (len(plan) - 10))

    if errors:
        return 1
    if future or (not trusted):
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())