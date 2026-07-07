#!/usr/bin/env python3
"""Recompone de forma determinista el bundle aislado del worker Python v1."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "src/main/resources/sourcecode/python/worker-src"
TARGET = ROOT / "src/main/resources/sourcecode/python/dms-python-engine-v1.py"
PARTS = (
    "00_protocol.pyfrag",
    "10_types.pyfrag",
    "20_relations.pyfrag",
    "30_members.pyfrag",
    "40_extraction.pyfrag",
    "50_runtime.pyfrag",
)

def main() -> None:
    payload = "".join((SOURCE / name).read_text(encoding="utf-8") for name in PARTS)
    TARGET.write_text(payload, encoding="utf-8")
    print(f"worker bundle regenerated: {TARGET}")

if __name__ == "__main__":
    main()
