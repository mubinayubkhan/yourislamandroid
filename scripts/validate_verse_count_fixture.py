#!/usr/bin/env python3
"""Validate and materialise the experimental Al-Kahf Medinan boundary deltas.

This tool never changes production app assets. It starts from the canonical
AlQuran Cloud quran-uthmani Surah 18, applies only source-documented boundary
changes, verifies exact phrase locations and negative controls, then writes a
review artifact under build/ when --output is supplied.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import unicodedata
import urllib.request
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
FIXTURE = ROOT / "app/src/main/assets/quran/verse-counts/medinan_al_kahf.json"
BOUNDARIES = ROOT / "app/src/main/assets/quran/verse-counts/medinan_al_kahf_boundaries.json"
API_URLS = [
    "https://api.alquran.cloud/v1/surah/18/quran-uthmani",
    "https://alquran.api.islamic.network/v1/surah/18/quran-uthmani",
    "https://alquran.api.alislam.ru/v1/surah/18/quran-uthmani",
]
EXPECTED = {"kufan": 110, "firstMedinan": 105, "laterMedinan": 105}


def normalise_arabic(text: str) -> str:
    text = unicodedata.normalize("NFKC", text).replace("\u0640", "")
    chars = []
    for ch in text:
        # The Uthmani dagger alif (small alif) is a combining mark but carries
        # a real alif in the underlying word, so preserve it for matching.
        if ch == "\u0670":
            chars.append("\u0627")
            continue
        category = unicodedata.category(ch)
        if category in {"Mn", "Me", "Cf"}:
            continue
        # Treat the Uthmani wasla/alif variants consistently for matching.
        if ch == "\u0671" or ch in {"\u0622", "\u0623", "\u0625"}:
            ch = "\u0627"
        # Some Uthmani orthographies use alif maqsurah where a modern
        # orthographic transcription uses ya; equate them for token matching.
        if ch == "\u0649":
            ch = "\u064A"
        # Standalone hamzah-on-alif spellings (ءا) correspond to alif-hamzah
        # spellings (آ/أ) in some Uthmani/transcription forms.
        if ch == "\u0621":
            ch = "\u0627"
        if ch == "\u0626":
            ch = "\u064A"
        if ch == "\u0624":
            ch = "\u0648"
        chars.append(ch)
    # Collapse orthographic doubles introduced by normalising hamzah seats.
    normalized = re.sub(r"ا{2,}", "ا", "".join(chars))
    return re.sub(r"([يو])\1+", r"\1", normalized)


def tokens(text: str) -> list[str]:
    cleaned = normalise_arabic(text)
    return re.findall(r"[\u0621-\u063A\u0641-\u064A\u066E-\u06D3\u06FA-\u06FC]+", cleaned)


def fetch_surah() -> tuple[dict[str, Any], str]:
    failures = []
    for api_url in API_URLS:
        try:
            request = urllib.request.Request(api_url, headers={"User-Agent": "YourIslam-VerseCount-Validator/1.0", "Accept": "application/json"})
            with urllib.request.urlopen(request, timeout=60) as response:
                payload = json.loads(response.read().decode("utf-8"))
            if payload.get("code") == 200 and isinstance(payload.get("data"), dict):
                return payload["data"], api_url
            failures.append(f"{api_url}: unexpected response status {payload.get('status')}")
        except Exception as exc:
            failures.append(f"{api_url}: {exc}")
    raise RuntimeError("Unable to retrieve canonical quran-uthmani text from AlQuran Cloud endpoints: " + " | ".join(failures))


def flatten_ayahs(ayahs: list[dict[str, Any]]) -> tuple[list[dict[str, Any]], list[int]]:
    flat: list[dict[str, Any]] = []
    end_offsets: list[int] = []
    for expected_number, ayah in enumerate(ayahs, start=1):
        if ayah.get("numberInSurah") != expected_number:
            raise ValueError(f"Non-sequential source Ayah: expected {expected_number}, got {ayah.get('numberInSurah')}")
        words = tokens(ayah.get("text", ""))
        if not words:
            raise ValueError(f"Empty tokenised source Ayah {expected_number}")
        for word_index, word in enumerate(words, start=1):
            flat.append({
                "wordIndex": len(flat) + 1,
                "word": word,
                "sourceAyah": expected_number,
                "sourceGlobalAyah": ayah.get("number"),
                "wordIndexInSourceAyah": word_index,
            })
        end_offsets.append(len(flat))
    return flat, end_offsets


def find_phrase(flat: list[dict[str, Any]], phrase: str, reference_ayah: int) -> dict[str, Any]:
    needle = tokens(phrase)
    if not needle:
        raise ValueError(f"Phrase has no Arabic tokens: {phrase!r}")
    words = [item["word"] for item in flat]
    matches = []
    for start in range(0, len(words) - len(needle) + 1):
        end = start + len(needle) - 1
        if words[start:end + 1] == needle:
            # The source reference is the Kufan Ayah locator. Constraining the
            # phrase to that Ayah disambiguates repeated phrases such as the
            # identical endings at references 18:89 and 18:92.
            if flat[start]["sourceAyah"] == reference_ayah and flat[end]["sourceAyah"] == reference_ayah:
                matches.append((start, end))
    if len(matches) != 1:
        ayah_words = [item["word"] for item in flat if item["sourceAyah"] == reference_ayah]
        anywhere = [start + 1 for start in range(0, len(words) - len(needle) + 1) if words[start:start + len(needle)] == needle]
        raise ValueError(
            f"Expected one match for {phrase!r} in Kufan reference Ayah {reference_ayah}, "
            f"found {len(matches)} there; whole-Surah match starts={anywhere}; "
            f"source-Ayah tokens={ayah_words}"
        )
    start, end = matches[0]
    result = dict(flat[end])
    result["phraseStartWordIndex"] = flat[start]["wordIndex"]
    result["matchedPhrase"] = phrase
    result["referenceAyahHint"] = reference_ayah
    return result


def boundary_record(flat: list[dict[str, Any]], offset: int, kind: str) -> dict[str, Any]:
    if offset < 1 or offset > len(flat):
        raise ValueError(f"Boundary offset out of range: {offset}")
    source = flat[offset - 1]
    return {
        "displayAyah": None,
        "wordIndex": offset,
        "lastWord": source["word"],
        "sourceAyah": source["sourceAyah"],
        "sourceGlobalAyah": source["sourceGlobalAyah"],
        "wordIndexInSourceAyah": source["wordIndexInSourceAyah"],
        "boundaryKind": kind,
    }


def build_sequence(flat: list[dict[str, Any]], kufan_ends: list[int], remove_ayahs: list[int],
                   insertion: dict[str, Any]) -> list[dict[str, Any]]:
    remove_offsets = {kufan_ends[n - 1] for n in remove_ayahs}
    if len(remove_offsets) != len(remove_ayahs):
        raise ValueError("Duplicate removal offsets")
    insert_offset = insertion["wordIndex"]
    if insert_offset in kufan_ends:
        raise ValueError(f"Medinan-only insertion unexpectedly equals a Kufan terminal: {insert_offset}")
    offsets = [offset for offset in kufan_ends if offset not in remove_offsets]
    offsets.append(insert_offset)
    offsets.sort()
    if len(offsets) != len(set(offsets)):
        raise ValueError("Duplicate boundary offsets after applying deltas")
    sequence = []
    for display_number, offset in enumerate(offsets, start=1):
        record = boundary_record(flat, offset, "medinan_inserted" if offset == insert_offset else "retained_kufan_terminal")
        record["displayAyah"] = display_number
        sequence.append(record)
    return sequence


def build_crosswalk(sequences: dict[str, list[dict[str, Any]]], flat: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """Create atomic word-range rows where all three numbering schemes overlap."""
    schemes = ("kufan", "firstMedinan", "laterMedinan")
    ends = {name: [row["wordIndex"] for row in sequences[name]] for name in schemes}
    all_ends = sorted(set().union(*(set(values) for values in ends.values())))
    result = []
    previous_end = 0
    cursors = {name: 0 for name in schemes}
    for end in all_ends:
        row = {
            "startWordIndex": previous_end + 1,
            "endWordIndex": end,
            "sourceGlobalAyahStart": flat[previous_end]["sourceGlobalAyah"],
            "sourceGlobalAyahEnd": flat[end - 1]["sourceGlobalAyah"],
        }
        for name in schemes:
            while cursors[name] < len(ends[name]) and ends[name][cursors[name]] < end:
                cursors[name] += 1
            if cursors[name] >= len(ends[name]):
                raise ValueError(f"{name} sequence does not cover crosswalk word {end}")
            row[name + "Ayah"] = cursors[name] + 1
        result.append(row)
        previous_end = end
    if previous_end != len(flat):
        raise ValueError("Crosswalk does not cover the complete Surah text")
    return result


def validate_and_generate(data: dict[str, Any], surah: dict[str, Any], source_url: str) -> dict[str, Any]:
    if surah.get("number") != 18 or len(surah.get("ayahs", [])) != EXPECTED["kufan"]:
        raise ValueError("Canonical API source is not Surah 18 with exactly 110 Kufan Ayahs")
    ayahs = surah["ayahs"]
    flat, kufan_ends = flatten_ayahs(ayahs)
    if len(kufan_ends) != 110:
        raise ValueError(f"Expected 110 Kufan Ayah ends, got {len(kufan_ends)}")

    resolved = []
    phrase_positions = {}
    for endpoint in data["endpoints"]:
        position = find_phrase(flat, endpoint["matchPhraseArabic"], endpoint["kufanAyah"])
        phrase_positions[endpoint["kufanAyah"]] = position
        kufan_terminal = kufan_ends[endpoint["kufanAyah"] - 1]
        if endpoint["kufan"] and position["wordIndex"] != kufan_terminal:
            raise ValueError(f"Source says Kufan counts 18:{endpoint['kufanAyah']}, but phrase is not at that Kufan Ayah end")
        if not endpoint["kufan"] and position["wordIndex"] == kufan_terminal:
            raise ValueError(f"Source says Kufan omits 18:{endpoint['kufanAyah']}, but phrase equals the Kufan Ayah end")
        resolved.append({
            "referenceAyah": endpoint["kufanAyah"],
            "firstMedinan": endpoint["firstMedinan"],
            "laterMedinan": endpoint["laterMedinan"],
            "kufan": endpoint["kufan"],
            **position,
        })

    expected_first_removals = sorted(e["kufanAyah"] for e in data["endpoints"] if e["kufan"] and not e["firstMedinan"])
    expected_later_removals = sorted(e["kufanAyah"] for e in data["endpoints"] if e["kufan"] and not e["laterMedinan"])
    expected_first_insertions = [e["kufanAyah"] for e in data["endpoints"] if not e["kufan"] and e["firstMedinan"]]
    expected_later_insertions = [e["kufanAyah"] for e in data["endpoints"] if not e["kufan"] and e["laterMedinan"]]
    if expected_first_removals != data["countReconciliation"]["firstMedinan"]["removeKufanEndAfterAyah"]:
        raise ValueError(f"First Medinan removal list does not match the source classifications: {expected_first_removals}")
    if expected_later_removals != data["countReconciliation"]["laterMedinan"]["removeKufanEndAfterAyah"]:
        raise ValueError(f"Later Medinan removal list does not match the source classifications: {expected_later_removals}")
    if expected_first_insertions != [data["countReconciliation"]["firstMedinan"]["insertAfterPhraseAtReferenceAyah"]]:
        raise ValueError(f"First Medinan insertion list does not match the source classifications: {expected_first_insertions}")
    if expected_later_insertions != [data["countReconciliation"]["laterMedinan"]["insertAfterPhraseAtReferenceAyah"]]:
        raise ValueError(f"Later Medinan insertion list does not match the source classifications: {expected_later_insertions}")

    for control in data["negativeControls"]:
        position = find_phrase(flat, control["matchPhraseArabic"], control["referenceAyah"])
        if position["wordIndex"] in kufan_ends:
            raise ValueError(f"Negative control was unexpectedly a Kufan terminal: {control['matchPhraseArabic']}")
        if position["wordIndex"] in {p["wordIndex"] for p in resolved}:
            raise ValueError(f"Negative control overlaps a disputed endpoint: {control['matchPhraseArabic']}")

    first_delta = data["countReconciliation"]["firstMedinan"]
    later_delta = data["countReconciliation"]["laterMedinan"]
    first_insert = phrase_positions[first_delta["insertAfterPhraseAtReferenceAyah"]]
    later_insert = phrase_positions[later_delta["insertAfterPhraseAtReferenceAyah"]]
    first = build_sequence(flat, kufan_ends, first_delta["removeKufanEndAfterAyah"], first_insert)
    later = build_sequence(flat, kufan_ends, later_delta["removeKufanEndAfterAyah"], later_insert)
    kufan = [boundary_record(flat, offset, "kufan_terminal") for offset in kufan_ends]
    for display_number, record in enumerate(kufan, start=1):
        record["displayAyah"] = display_number
    if len(first) != EXPECTED["firstMedinan"] or len(later) != EXPECTED["laterMedinan"]:
        raise ValueError(f"Count mismatch: First={len(first)}, Later={len(later)}")
    if any(sequence[-1]["wordIndex"] != len(flat) for sequence in (first, later, kufan)):
        raise ValueError("Final boundary must terminate the complete Surah text")
    sequences = {"kufan": kufan, "firstMedinan": first, "laterMedinan": later}
    crosswalk = build_crosswalk(sequences, flat)
    if sum(row["endWordIndex"] - row["startWordIndex"] + 1 for row in crosswalk) != len(flat):
        raise ValueError("Crosswalk word coverage is incomplete")

    text_digest = hashlib.sha256(" ".join(item["word"] for item in flat).encode("utf-8")).hexdigest()
    return {
        "schemaVersion": 1,
        "status": "generated_validation_artifact_not_runtime_data",
        "surahNumber": 18,
        "surahName": "Al-Kahf",
        "source": {"api": source_url, "edition": "quran-uthmani", "textSha256": text_digest},
        "sourceCounts": {"kufan": len(kufan_ends), "totalWords": len(flat)},
        "disputedEndpoints": resolved,
        "negativeControlsValidated": len(data["negativeControls"]),
        "sequences": sequences,
        "crosswalk": {
            "description": "Each row is a contiguous word range within which the displayed Ayah number is stable in all three counting traditions.",
            "rowCount": len(crosswalk),
            "rows": crosswalk,
        },
        "counts": {"kufan": len(kufan), "firstMedinan": len(first), "laterMedinan": len(later)},
        "runtimeReady": False,
    }


def validate_committed_boundaries(generated: dict[str, Any]) -> None:
    committed = json.loads(BOUNDARIES.read_text(encoding="utf-8"))
    if committed.get("runtimeReady") is not False:
        raise ValueError("Research boundary data must remain runtimeReady=false until app integration is reviewed")
    if committed["source"]["textSha256"] != generated["source"]["textSha256"]:
        raise ValueError("Committed boundary data was generated from a different canonical Arabic text digest")
    if committed["source"]["wordCount"] != generated["sourceCounts"]["totalWords"]:
        raise ValueError("Committed boundary data word count does not match canonical source")
    if committed["counts"] != {"kufan": 110, "firstMedinan": 105, "laterMedinan": 105}:
        raise ValueError("Committed boundary data has unexpected verse totals")
    for scheme in ("firstMedinan", "laterMedinan"):
        generated_rows = generated["sequences"][scheme]
        offsets = [row["wordIndex"] for row in generated_rows]
        global_ids = [row["sourceGlobalAyah"] for row in generated_rows]
        if committed["sequences"][scheme]["wordEndOffsets"] != offsets:
            raise ValueError(f"Committed {scheme} word-end offsets do not match live canonical text")
        if committed["sequences"][scheme]["sourceGlobalAyahAtEnd"] != global_ids:
            raise ValueError(f"Committed {scheme} global Ayah mapping does not match live canonical text")
        if len(offsets) != 105 or offsets != sorted(set(offsets)):
            raise ValueError(f"Committed {scheme} offsets are not 105 unique ordered boundaries")
        if global_ids[0] != 2141 or global_ids[-1] != 2250:
            raise ValueError(f"Committed {scheme} global Ayah range is incorrect")


def validate_fixture(data: dict[str, Any]) -> None:
    if data.get("schemaVersion") != 2 or data.get("surahNumber") != 18:
        raise ValueError("Unexpected fixture schema or Surah")
    if len(data.get("endpoints", [])) != 11:
        raise ValueError("Expected exactly eleven source-documented disputed positions")
    for endpoint in data["endpoints"]:
        if endpoint["reviewStatus"] != "source_explicit":
            raise ValueError(f"Unreviewed endpoint: {endpoint}")
    by_ref = {item["kufanAyah"]: item for item in data["endpoints"]}
    expected = {
        13: (True, True, True), 22: (False, True, False), 23: (True, False, True),
        32: (False, True, True), 35: (True, False, True), 84: (False, True, True),
        85: (False, False, True), 86: (True, False, False), 89: (False, False, True),
        92: (False, False, True), 103: (False, False, True),
    }
    for reference, flags in expected.items():
        item = by_ref[reference]
        actual = (item["firstMedinan"], item["laterMedinan"], item["kufan"])
        if actual != flags:
            raise ValueError(f"Classification mismatch at Kufan reference 18:{reference}: {actual} != {flags}")
    for scheme in ("firstMedinan", "laterMedinan"):
        delta = data["countReconciliation"][scheme]
        if 110 - len(delta["removeKufanEndAfterAyah"]) + 1 != 105:
            raise ValueError(f"Incorrect {scheme} arithmetic delta")
    if len(data.get("negativeControls", [])) != 5:
        raise ValueError("Expected five source-documented negative controls")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--fetch-api", action="store_true", help="Fetch canonical Uthmani Surah 18 and resolve word offsets")
    parser.add_argument("--output", type=Path, help="Write generated sequence artifact (never app runtime data)")
    args = parser.parse_args()
    data = json.loads(FIXTURE.read_text(encoding="utf-8"))
    validate_fixture(data)
    print("Fixture classifications and count deltas: PASS")
    if args.fetch_api:
        surah, source_url = fetch_surah()
        generated = validate_and_generate(data, surah, source_url)
        validate_committed_boundaries(generated)
        print(f"Canonical text mapping: PASS ({generated['sourceCounts']['totalWords']} words)")
        print("Committed 105-boundary word-offset and global-Ayah arrays: PASS")
        print(f"First Medinan: {generated['counts']['firstMedinan']} boundaries")
        print(f"Later Medinan: {generated['counts']['laterMedinan']} boundaries")
        print(f"Negative controls: {generated['negativeControlsValidated']} PASS")
        if args.output:
            output = args.output if args.output.is_absolute() else ROOT / args.output
            output.parent.mkdir(parents=True, exist_ok=True)
            output.write_text(json.dumps(generated, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
            print(f"Generated validation artifact: {output}")
    else:
        print("Live word-offset validation skipped; pass --fetch-api to run it.")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        raise
