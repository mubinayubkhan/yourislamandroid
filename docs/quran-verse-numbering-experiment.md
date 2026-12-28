# Experimental Quran verse numbering

## Scope

This branch is an isolated experiment based on `feature/quran-foundation-3.2`.
The production/default reader remains on the existing Kufan numbering. Do not merge
this experiment into the production branch until the verse-boundary data and audio
mapping have been independently checked.

## First comparison fixture: Surah Al-Kahf

A peer-reviewed study of 18th-century Quran manuscripts independently confirms
the Al-Kahf totals and discusses the Medinan I/II distinctions. Obaray's 2021
source provides the detailed endpoint table on printed pages 53–54. These are
the two most clearly corroborated distinctions:

- At the complete phrase **`mā yaʿlamuhum illā qalīl`** (within the passage
  commonly referenced as Al-Kahf 18:22 in Kufan numbering), Nurtawab identifies
  the Later Medinan count as marking an ending while the First Medinan count does
  not. Obaray's table also lists an earlier endpoint after `mā yaʿlamuhum`, but
  labels the relevant counted/disregarded groups only as “Madanī”; the Awwal/Akhīr
  assignment is unresolved and must not be guessed.
- At **`innī fāʿilun dhālika ghadan`** (within the passage commonly referenced
  as Al-Kahf 18:23 in Kufan numbering), the Later Medinan count does not mark a
  verse ending; the First Medinan count does.

Primary working reference: Muhammad Riyaadh Obaray, *Qur’anic Verse Enumeration: Its Study and Transmission: A Simplified Study of the Didactic Poem Nāẓhimāt al-Zuhr* (al-Tanzil Institute, 2021), Surah Al-Kahf, printed pp. 53–54. The work explains the verse-ending classifications and identifies its basis in al-Shāṭibī’s *Nāẓhimat al-Zuhr*, itself based on Abū ʿAmr al-Dānī’s *al-Bayān fī ʿAdd Āy al-Qurʾān*:
https://assets.al-tanzil.co.za/books/quranic-verse-enumeration-nathimat-al-zuhr/quranic-verse-enumeration-nathimat-al-zuhr.pdf

Secondary manuscript context: Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century Banten Qur’ans A.51, W.277 and RAS Arabic 4”, *Indonesia and the Malay World* (2023).

The app asset `medinan_al_kahf.json` records the Al-Kahf source endpoints, the reported totals (Kufan 110; First and Later Medinan 105 each), source metadata, and an explicitly unresolved row after `mā yaʿlamuhum`. This remains a research fixture, not a complete machine-readable numbering dataset. The eleven entries are disputed endpoint locations from the source table, not the complete 105-boundary sequence for either Medinan count. No reader verse numbering, audio, bookmarks, or progress behavior is changed by this commit.

## Implementation safeguards

1. Keep the existing AlQuran Cloud global Ayah IDs as stable internal identities.
2. Treat displayed verse numbers as a separate, selectable numbering layer.
3. Do not merge or split displayed Ayahs until exact word-level boundaries have
   been validated for every affected Surah.
4. Preserve existing audio edition IDs and playback code. A displayed segment
   that spans multiple source Ayahs must not silently play only one source Ayah.
5. Keep bookmarks and reading-resume references tied to stable source Ayah IDs,
   not to a numbering scheme's display number.
6. Keep the Kufan count as the default. This branch is for comparison and testing.

## Next validation steps

- Obtain a complete, independently verifiable First Medinan and Later Medinan
  verse-ending dataset.
- Compare its per-Surah totals and exact endpoints against classical references
  (including al-Dani's *al-Bayan fi 'add ay al-Qur'an*) and published manuscript
  studies.
- Build a read-only comparison view first; only then consider alternate display
  numbering and audio/bookmark compatibility tests.


## Research update: Al-Kahf source cross-check (28 December 2026)

The Obaray source is now directly accessible and its Al-Kahf table has been
checked against the independent study by Ervan Nurtawab (2023).

- Obaray, printed p. 53, reports 105 verses for both Medinan counts and lists
  the first Al-Kahf endpoint differences.
- Obaray, printed p. 54, lists the remaining disputed endpoints and explicitly
  distinguishes Madanī Awwal from Madanī Akhīr at several positions.
- Nurtawab, *Indonesia and the Malay World* 51(150), pp. 119–142, independently
  reports 105 for both Medinan systems and 110 for Kufan, and explains that
  Medinan II marks the end after the complete phrase
  `mā yaʿlamuhum illā qalīl`, unlike Medinan I.
- The earlier endpoint after `mā yaʿlamuhum` remains unresolved: Obaray's table
  uses the generic label “Madanī” in both the counted-by and disregarded-by
  columns. The fixture deliberately retains null values there.

The fixture metadata now records expected totals and explicitly states that it
is not runtime-ready. The next task is to resolve the ambiguous endpoint from
an explicit primary source, then align every confirmed Arabic endpoint with the
app's canonical Ayah text and build deterministic count-validation tests.
