"""Rebuild from this directory with python3 generate.py (Clang and LLVM)."""
from pathlib import Path
import subprocess
import tempfile
import struct


def generate(game, revision):
    # Hook order: EXP message, Rare Candy, Day Care step, withdrawal, preview.
    # Each CRC covers all displaced instructions, including the return gap.
    rs = game in ("AXVE", "AXPE")
    # Gym Leaders, Drake, then Steven or Wallace.
    leaders = [265, 266, 267, 268, 269, 270, 271, 272, 264, 335]
    if rs:
        shift = 32 * revision
        first, elite4, clear = 0x807, 0x4e0, 0x804
        stats = (0x1fec18 if game == "AXVE" else 0x1feba8) + 24 * revision
        table, exp = stats - 0xe71c, stats - 0xca0
        sites = [0x20490, 0x3e5ee, 0x421ce + shift, 0x415b2 + shift, 0x41676 + shift]
        spans = [8, 10, 14, 20, 10]
        crcs = [0x31c60628, 0x5fa867a0, 0xd0d628ff,
                0xe1ac5ac8 if revision else 0x871e66a4,
                0x5015bfec if revision else 0xce873]
        flag = 0x69340 + shift + (4 if game == "AXPE" else 0)
        box, mon = 0x3cbfc, 0x3cb60
        index, party, text = 0x2016018, 0x2024360, 0x30041c0
    elif game == "BPEE":
        first, elite4, clear = 0x867, 0x4fe, 0x864
        table, exp, stats = 0x310030, 0x31f72c, 0x3203cc
        sites = [0x4a78e, 0x6c172, 0x70ae0, 0x6fd24, 0x6fdfe]
        spans = [10, 10, 12, 16, 10]
        crcs = [0x3d54010e, 0x1371a766, 0x2d89621e, 0x1f6bf848, 0xe730d9b0]
        flag, box, mon = 0x9d790, 0x6a674, 0x6a518
        index, party, text = 0x202449c, 0x20244ec, 0x2022f58
    else:
        first, elite4, clear = 0x820, 0x4bb, 0x82c
        table = (0x23eac8 if game == "BPRE" else 0x23eaa4) + 112 * revision
        exp, stats = table + 0x1501c, table + 0x15cbc
        # Sabrina before Blaine, Gym Giovanni, then the first Lance and Champion battles.
        leaders = [414, 415, 416, 417, 418, 420, 419, 350, 413, 438, 439, 440]
        sites = [x + 20 * revision for x in (0x21eb6, 0x4182a, 0x462e0, 0x45688, 0x4575e)]
        spans = [10, 10, 12, 16, 10]
        crcs = [0x3d54010e, 0x3ddf7033, 0x2d89621e, 0xa626fa8a, 0x5d3474]
        flag, box, mon = [x + 20 * revision for x in (0x6e6d0, 0x3fd44, 0x3fbe8)]
        index, party, text = 0x2023fe8, 0x2024284, 0x2022ab8

    defines = dict(RS=int(rs), FIRST=first, ELITE4=elite4, CHAMPIONS=len(leaders) - 9, CLEAR=clear, FLAG=flag + 0x8000001,
                   MON=mon + 0x8000001, BOX=box + 0x8000001, EXP=exp + 0x8000000,
                   STATS=stats + 0x8000000, INDEX=index, PARTY=party, TEXT=text)
    for key, site, span in zip("BCSWP", sites, spans):
        defines[key + "_RETURN"] = 0x8000001 + site + span
    trainers = ", ".join(hex(0x8000000 + table + 40 * i) for i in leaders)
    asm = "".join(f".equ {key},{value}\n" for key, value in defines.items())
    asm += Path("caps.s").read_text().replace("TRAINERS", trainers)
    with tempfile.TemporaryDirectory() as tmp:
        obj = Path(tmp) / "caps.o"
        raw = Path(tmp) / "caps.raw"
        subprocess.run(["clang", "--target=arm-none-eabi", "-x", "assembler", "-c",
                        "-o", obj, "-"], input=asm.encode(), check=True)
        subprocess.run(["llvm-objcopy", "-O", "binary", "-j", ".text", obj, raw], check=True)
        symbols = subprocess.check_output(["llvm-nm", obj], text=True).splitlines()
        offsets = {name: int(addr, 16) for addr, kind, name in map(str.split, symbols) if kind == "t"}
        # Five big-endian descriptors followed by position-independent Thumb code.
        hooks = ["battle", "candy", "step", "withdraw", "preview"]
        with Path(f"../../level_caps/{game}{revision}.patch").open("wb") as out:
            for site, span, crc, hook in zip(sites, spans, crcs, hooks):
                out.write(struct.pack(">IHIH", site, span, crc, offsets[hook]))
            out.write(raw.read_bytes())


for code in ("AXVE", "AXPE", "BPEE", "BPRE", "BPGE"):
    # Ruby/Sapphire revisions 1 and 2 use identical code and data addresses.
    for rev in range(1 if code == "BPEE" else 2):
        generate(code, rev)
