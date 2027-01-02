#!/usr/bin/env python3
"""Canonical-text and mutation tests for all six Hud non-endpoint controls."""
import importlib.util, json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FIXTURE = ROOT / "app/src/main/assets/quran/verse-counts/medinan_hud.json"
VALIDATOR = ROOT / "scripts/validate_hud_verse_count_fixture.py"
spec = importlib.util.spec_from_file_location("hud_validator", VALIDATOR)
hud = importlib.util.module_from_spec(spec)
spec.loader.exec_module(hud)

EXPECTED = [
    (5, "يَعْلَمُ مَا يُسِرُّونَ وَمَا يُعْلِنُونَ"),
    (39, "فَسَوْفَ تَعْلَمُونَ"),
    (40, "وَفَارَ التَّنُّورُ"),
    (91, "فِينَا ضَعِيفًا"),
    (93, "سَوْفَ تَعْلَمُونَ"),
    (103, "ذَلِكَ يَوْمٌ مَجْمُوعٌ لَهُ النَّاسُ"),
]

def check_flags(controls):
    actual = [(x.get("referenceAyah"), x.get("matchPhraseArabic")) for x in controls]
    if actual != EXPECTED:
        raise ValueError(f"Expected six exact controls in source order, got {actual}")
    for item in controls:
        for scheme in ("kufan", "firstMedinan", "laterMedinan"):
            if item.get(scheme) is not False:
                raise ValueError(f"{item.get('matchPhraseArabic')!r} incorrectly classified for {scheme}")

def main():
    data = json.loads(FIXTURE.read_text(encoding="utf-8"))
    controls = data.get("negativeControls", [])
    check_flags(controls)
    surah, url = hud.fetch()
    flat, kufan_ends = hud.flatten(surah["ayahs"])
    resolved = {}
    for item in data["endpoints"]:
        resolved[(item["referenceAyah"], item["matchPhraseArabic"])] = hud.locate(
            flat, item["matchPhraseArabic"], item["referenceAyah"])
    first_delta = data["countReconciliation"]["firstMedinan"]
    later_delta = data["countReconciliation"]["laterMedinan"]
    first_insert = next(v for (ref, phrase), v in resolved.items() if ref == 86)
    later_insert = first_insert
    later_replace = next(v for (ref, phrase), v in resolved.items()
                         if ref == 82 and phrase == later_delta["replaceWithPhrase"])
    first = hud.sequence(flat, kufan_ends, first_delta["removeKufanEndAfterAyah"], first_insert)
    later = hud.sequence(flat, kufan_ends, later_delta["removeKufanEndAfterAyah"], later_insert,
                         {"referenceAyah": later_delta["replaceKufanEndAfterAyah"],
                          "wordIndex": later_replace["wordIndex"]})
    first_offsets = {x["wordIndex"] for x in first}
    later_offsets = {x["wordIndex"] for x in later}
    disputed_offsets = {x["wordIndex"] for x in resolved.values()}
    for item in controls:
        pos = hud.locate(flat, item["matchPhraseArabic"], item["referenceAyah"])
        offset = pos["wordIndex"]
        if offset in kufan_ends: raise ValueError(f"Control is a Kufan endpoint: {item}")
        if offset in first_offsets: raise ValueError(f"Control is a First Medinan endpoint: {item}")
        if offset in later_offsets: raise ValueError(f"Control is a Later Medinan endpoint: {item}")
        if offset in disputed_offsets: raise ValueError(f"Control overlaps a disputed endpoint: {item}")
    # Deliberately corrupt each of the 18 scheme flags, one at a time.
    for index in range(6):
        for scheme in ("kufan", "firstMedinan", "laterMedinan"):
            changed = json.loads(json.dumps(controls))
            changed[index][scheme] = True
            try:
                check_flags(changed)
            except ValueError:
                continue
            raise AssertionError(f"Mutation escaped detection: control {index + 1}, {scheme}")
    print("Hud negative controls: 6/6 located uniquely in canonical quran-uthmani text")
    print("Hud negative controls: none is a Kufan, First Medinan, or Later Medinan boundary")
    print("Mutation tests: PASS (18/18 deliberately incorrect classifications rejected)")
    print("Source:", url)

if __name__ == "__main__":
    main()
