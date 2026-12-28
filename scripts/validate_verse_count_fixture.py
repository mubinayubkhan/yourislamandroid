#!/usr/bin/env python3
"""Validate source-backed invariants in the experimental Al-Kahf fixture.

This intentionally does not claim the disputed-terminal fixture is a complete
105-Ayah numbering sequence. It protects the sourced classifications while the
full ordered terminal maps are being assembled.
"""
import json
from pathlib import Path

FIXTURE = Path("app/src/main/assets/quran/verse-counts/medinan_al_kahf.json")


def main() -> None:
    data = json.loads(FIXTURE.read_text(encoding="utf-8"))
    assert data["surahNumber"] == 18
    assert data["referenceNumbering"] == "Kufan"
    assert data["counts"] == {
        "kufan": 110,
        "firstMedinan": 105,
        "laterMedinan": 105,
        "status": "source_reported_totals",
    }
    assert data["validation"]["runtimeReady"] is False
    assert data["validation"]["unresolvedEndpointCount"] == 0
    reconciliation = data["countReconciliation"]
    assert 110 - len(reconciliation["firstMedinan"]["removedKufanOnly"]) + len(reconciliation["firstMedinan"]["addedMedinanOnly"]) == 105
    assert 110 - len(reconciliation["laterMedinan"]["removedKufanOnly"]) + len(reconciliation["laterMedinan"]["addedMedinanOnly"]) == 105
    assert reconciliation["firstMedinan"]["result"] == 105
    assert reconciliation["laterMedinan"]["result"] == 105

    endpoints = data["endpoints"]
    keys = [(e["kufanAyah"], e["afterArabic"]) for e in endpoints]
    assert len(keys) == len(set(keys)), "Duplicate source endpoint key"
    assert all(e["reviewStatus"] == "source_explicit" for e in endpoints)

    by_key = {(e["kufanAyah"], e["afterArabic"]): e for e in endpoints}
    after_qalila = by_key[(22, "قَلِيلًا")]
    assert (after_qalila["firstMedinan"], after_qalila["laterMedinan"], after_qalila["kufan"]) == (False, True, False)

    after_huda = by_key[(13, "هُدًى")]
    assert (after_huda["firstMedinan"], after_huda["laterMedinan"], after_huda["kufan"]) == (True, True, True)

    after_ghadan = by_key[(23, "غَدًا")]
    assert (after_ghadan["firstMedinan"], after_ghadan["laterMedinan"], after_ghadan["kufan"]) == (True, False, True)

    print(f"Validated {len(endpoints)} source-backed Al-Kahf disputed endpoints.")
    print("Reported chapter totals: Kufan 110; First Medinan 105; Later Medinan 105.")
    print("Boundary-delta reconciliation: First Medinan 105; Later Medinan 105.")
    print("Full ordered numbering sequences are not yet available or runtime-ready.")


if __name__ == "__main__":
    main()
