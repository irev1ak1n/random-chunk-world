"""Builds docs/FREQUENCIES.md and docs/MATERIALS.md from the offline sampling and the dumped catalogs.

Run `gradlew :core:test` first (it writes core/build/frequencies-*.tsv and frequency-summary-*.txt).
"""
import re
import subprocess
from collections import Counter, defaultdict
from pathlib import Path

root = Path(__file__).parent.parent
VERSIONS = ("1.20.1", "1.21.1", "1.21.11", "26.3")
PREVIOUS = "4abf36a"
SPECIAL = ("minecraft:tnt", "minecraft:water", "minecraft:lava", "minecraft:air")


def previous(version):
    """Shares of the four special chunks and of the categories in the old implementation, classic preset."""
    text = subprocess.run(["git", "show", f"{PREVIOUS}:docs/FREQUENCIES.md"], cwd=root, capture_output=True,
                          text=True, encoding="utf-8").stdout
    block = text.split("# Material frequencies, Minecraft ")
    block = next((b for b in block if b.startswith(version)), None)
    if block is None:
        return None
    classic = block.split("## classic")[1].split("## balanced")[0]
    special = dict(re.findall(r"- (minecraft:\w+): ([\d.]+)%", classic))
    rows = re.findall(r"\| (\w+) \| [\d-]+ \| ([\d.]+)% \| ([\d.]+)% \|", classic)
    pool = int(re.search(r"Pool: (\d+) materials", block).group(1))
    sizes = {c: int(n) for c, n in re.findall(r"(\w+) (\d+),", block.split("Pool:")[1].split("\n")[0])}
    return special, rows, pool, sizes


def table(version):
    rows = []
    for line in (root / "core" / "build" / f"frequencies-{version}.tsv").read_text(encoding="utf-8").splitlines()[1:]:
        material, category, expected, drawn, z, final = line.split("\t")
        rows.append((material, category, float(expected), int(drawn), float(z), int(final)))
    return rows


def frequencies():
    out = ["# Material frequencies",
           "",
           "Every block in the pool has the same weight, so each one has the same chance of being chosen for a chunk.",
           "The numbers below come from `FrequencyReportTest`, which asks the same `ChunkPlan` that production uses",
           "(no chunk is generated) over the real pools dumped from running servers (`/randomchunks catalog`).",
           "Raw counts for every block are in `core/build/frequencies-VERSION.tsv` after the test has run;",
           "the per-block table is reproduced at the end of each section.", ""]
    for version in VERSIONS:
        summary = (root / "core" / "build" / f"frequency-summary-{version}.txt").read_text(encoding="utf-8")
        rows = table(version)
        total = sum(r[3] for r in rows)
        final_total = sum(r[5] for r in rows)
        old = previous(version)
        old_special, old_rows, old_pool, old_sizes = old or ({}, [], 0, {})
        old_per_block = {c: float(d) / old_sizes[c] for c, d, f in old_rows if old_sizes.get(c)}
        n = len(rows)
        out += [f"## Minecraft {version}", "", "```", summary.strip(), "```", ""]
        head = ["| material | expected | drawn | after safety rules |", "|---|---|---|---|"]
        if old:
            head = ["| material | expected | drawn | after safety rules | previous implementation (classic) |",
                    "|---|---|---|---|---|"]
        out += ["Before the safety rules (the draw) and after them (the final chunk material), each over "
                f"{total:,} chunk selections:", "", *head]
        for material in SPECIAL + ("minecraft:diamond_block", "minecraft:ancient_debris", "minecraft:stone",
                                   "minecraft:oak_planks", "minecraft:cobblestone", "minecraft:white_wool"):
            row = next((r for r in rows if r[0] == material), None)
            if row is None:
                continue
            line = f"| {material} | {100 / n:.4f}% | {100 * row[3] / total:.4f}% | {100 * row[5] / final_total:.4f}% |"
            if old:
                before = old_special.get(material)
                line += (f" {(before + '%') if before else 'about ' + format(old_per_block.get(row[1], 0), '.2f') + '% (its category share divided by its size)'} |")
            out.append(line)
        if old:
            out += ["", "Previous implementation, share of all chunks by category (classic preset, drawn / final):", "",
                    "| category | drawn | final |", "|---|---|---|"]
            out += [f"| {c} | {d}% | {f}% |" for c, d, f in old_rows]
            out += ["", f"The previous pool had {old_pool} blocks including 19 falling ones, drawn through category "
                    "weights and regional weights, so one special block was about eight times as likely as one ordinary "
                    "block. Now every one of the "
                    f"{n} blocks is drawn with {100 / n:.4f}%.", ""]
        else:
            out += ["", f"Every one of the {n} blocks is drawn with {100 / n:.4f}%.", ""]
        shares = Counter()
        for material, category, expected, drawn, z, final in rows:
            shares[category] += final
        out += ["Final share by category (this is only the number of blocks in the category, not a weight):", "",
                "| category | blocks | final share |", "|---|---|---|"]
        counts = Counter(r[1] for r in rows)
        out += [f"| {c} | {counts[c]} | {100 * shares[c] / final_total:.2f}% |" for c in sorted(counts)]
        out += ["", "<details><summary>Every block: expected, drawn, deviation, final</summary>", "",
                "| block | category | expected | drawn | z | final |", "|---|---|---|---|---|---|"]
        out += [f"| {m} | {c} | {e:.1f} | {d} | {z:+.2f} | {f} |" for m, c, e, d, z, f in rows]
        out += ["", "</details>", ""]
    (root / "docs" / "FREQUENCIES.md").write_text("\n".join(out), encoding="utf-8")


def materials():
    out = ["# Materials",
           "",
           "Generated from `/randomchunks catalog` on a running server of each version. **Eligible** blocks are the "
           "pool: each has the same weight. **Excluded** blocks can never fill a chunk; the reason is given.", ""]
    for version in VERSIONS:
        eligible, excluded = {}, defaultdict(list)
        for line in (root / "core" / "src" / "test" / "resources" / f"catalog-{version}.txt").read_text(
                encoding="utf-8").splitlines():
            parts = line.split(" ", 2)
            if len(parts) == 2:
                eligible[parts[0]] = parts[1]
            elif len(parts) == 3:
                excluded[parts[2]].append(parts[0].replace("minecraft:", ""))
        out += [f"## Minecraft {version}", "",
                f"Eligible: {len(eligible)} blocks, each {100 / len(eligible):.4f}% before the safety rules.", ""]
        by_category = defaultdict(list)
        for material, category in eligible.items():
            by_category[category].append(material.replace("minecraft:", ""))
        for category in sorted(by_category):
            out += [f"**{category}** ({len(by_category[category])}): " + ", ".join(sorted(by_category[category])), ""]
        out += [f"Excluded: {sum(len(v) for v in excluded.values())} blocks.", ""]
        for reason in sorted(excluded, key=lambda r: (r == "not a full block", r)):
            names = sorted(excluded[reason])
            out += [f"**{reason}** ({len(names)}): " + ", ".join(names), ""]
    (root / "docs" / "MATERIALS.md").write_text("\n".join(out), encoding="utf-8")


frequencies()
materials()
print("written docs/FREQUENCIES.md and docs/MATERIALS.md")
