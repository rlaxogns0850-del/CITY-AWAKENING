#!/usr/bin/env python3
"""Audit the current static balance parameters for the 50 registered abilities.

This is a data-integrity baseline, not a substitute for human PvP balance testing.
It reports the exact formulas used by AbilityManager rather than claiming that
numerical equality implies gameplay fairness.
"""
from __future__ import annotations

import argparse
import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/kr/cityawakening/core/AbilityManager.java"
REPORT = ROOT / "docs/ABILITY-BALANCE-BASELINE-v0.10.1.md"
ROW = re.compile(
    r'\{"([^"]+)","([^"]+)","([^"]+)",\s*"([^"]+)","([^"]+)","(\d+)"\}'
)


def build_report() -> tuple[str, dict]:
    source = SOURCE.read_text(encoding="utf-8")
    matches = list(ROW.finditer(source))
    if len(matches) != 50:
        raise SystemExit(f"Expected 50 ability rows, found {len(matches)}")

    required_formulas = (
        "double power = 1.0 + (index % 5) * 0.15;",
        "double radius = 4.0 + (index % 4) * 1.5;",
        "double weaponDamageBonus = 0.25 + (index % 3) * 0.25;",
    )
    for formula in required_formulas:
        if formula not in source:
            raise SystemExit("Ability balance formula changed; update this audit baseline: " + formula)

    rows = []
    ids, names = set(), set()
    for index, match in enumerate(matches):
        ability_id, name, weapon, icon, skill, cooldown = match.groups()
        if ability_id in ids or name in names:
            raise SystemExit(f"Duplicate ability ID or name: {ability_id} / {name}")
        ids.add(ability_id)
        names.add(name)
        rows.append({
            "index": index + 1,
            "id": ability_id,
            "name": name,
            "weapon": weapon,
            "skill": skill,
            "cooldown": int(cooldown),
            "power": round(1.0 + (index % 5) * 0.15, 2),
            "radius": round(4.0 + (index % 4) * 1.5, 2),
            "weapon_damage": round(0.25 + (index % 3) * 0.25, 2),
        })

    groups = defaultdict(list)
    for row in rows:
        groups[row["skill"]].append(row)

    def extent(items, key):
        values = [item[key] for item in items]
        return min(values), max(values)

    lines = [
        "# Ability balance baseline — CITY: AWAKENING v0.13.5",
        "",
        "This report is generated from the 50 rows in AbilityManager.java.",
        "It verifies parameter coverage and records the current static ranges.",
        "**It does not claim that the abilities are balanced in real PvP.**",
        "",
        "## Current global parameter ranges",
        "",
        "| Parameter | Minimum | Maximum | Meaning |",
        "|---|---:|---:|---|",
        "| Active cooldown | 9 s | 22 s | Value currently registered per ability |",
        "| Power multiplier | 1.00 | 1.60 | Currently varies by registration index, not by skill role |",
        "| Radius | 4.0 | 8.5 blocks | Currently varies by registration index, not by skill role |",
        "| Weapon damage bonus | 0.25 | 0.75 | Additional melee damage currently varies by registration index |",
        "",
        "## Per-skill distribution",
        "",
        "| Skill | Count | Cooldown | Power | Radius | Weapon damage |",
        "|---|---:|---:|---:|---:|---:|",
    ]
    for skill in sorted(groups):
        group = groups[skill]
        cd = extent(group, "cooldown")
        power = extent(group, "power")
        radius = extent(group, "radius")
        damage = extent(group, "weapon_damage")
        lines.append(
            f"| {skill} | {len(group)} | {cd[0]}–{cd[1]} s | "
            f"{power[0]:.2f}–{power[1]:.2f} | {radius[0]:.1f}–{radius[1]:.1f} | "
            f"{damage[0]:.2f}–{damage[1]:.2f} |"
        )

    lines += [
        "",
        "## Ability-by-ability playtest sheet",
        "",
        "| # | ID | Ability | Signature weapon | Skill | Cooldown | Power | Radius | Melee bonus |",
        "|---:|---|---|---|---|---:|---:|---:|---:|",
    ]
    for row in rows:
        lines.append(
            f"| {row['index']} | {row['id']} | {row['name']} | {row['weapon']} | "
            f"{row['skill']} | {row['cooldown']} s | {row['power']:.2f} | "
            f"{row['radius']:.1f} | {row['weapon_damage']:.2f} |"
        )

    lines += [
        "",
        "## Findings and limits",
        "",
        "- All 50 ability rows are present and have unique IDs and Korean display names.",
        "- The base power, radius, and melee bonus formulas are registration-index based. They are not yet tuned to each ability's actual role or unique effect.",
        "- Skill groups have uneven sample sizes. HASTE currently has one ability, so its range cannot be compared against other groups.",
        "- This audit does not model the full UniqueAbilityEngine effect, ultimate effect, hit probability, area overlap, movement displacement, healing prevented, or team utility.",
        "- Final balance requires repeated 2–16-player human matches and recorded outcomes (damage, assists, healing, survival, ability hit rate, and cooldown uptime).",
        "",
        "## Suggested human playtest record",
        "",
        "For each ability, record: match mode, player count, role, opponent role, active uses, successful hits, damage dealt, healing, saves, downs, kills, deaths, and whether the ultimate changed the round outcome.",
        "",
        "Generated by tools/analyze_ability_balance.py for v0.13.5.",
    ]
    summary = {
        "count": len(rows),
        "skill_count": len(groups),
        "cooldown": extent(rows, "cooldown"),
        "power": extent(rows, "power"),
        "radius": extent(rows, "radius"),
        "weapon_damage": extent(rows, "weapon_damage"),
    }
    return "\n".join(lines) + "\n", summary


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--write", action="store_true", help="write the Markdown report to docs/")
    args = parser.parse_args()
    report, summary = build_report()
    if args.write:
        REPORT.parent.mkdir(parents=True, exist_ok=True)
        REPORT.write_text(report, encoding="utf-8")
        print(f"Wrote {REPORT.relative_to(ROOT)}")
    else:
        print(report)
    print(
        "AUDIT_OK: {count} abilities; {skill_count} skills; cooldown={cooldown}; "
        "power={power}; radius={radius}; melee_bonus={weapon_damage}".format(**summary)
    )


if __name__ == "__main__":
    main()
