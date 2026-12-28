# Experimental Quran verse numbering

## Scope

This branch is an isolated experiment based on `feature/quran-foundation-3.2`.
The production/default reader remains on the existing Kufan numbering. Do not merge
this experiment into the production branch until the verse-boundary data and audio
mapping have been independently checked.

## First comparison fixture: Surah Al-Kahf

A peer-reviewed study of 18th-century Quran manuscripts summarises eleven
disputed verse-ending positions in Al-Kahf. Its comparison of the recognised
systems gives two particularly useful distinctions:

- At the phrase **`mā yaʿlamuhum illā qalīl`** (within the passage commonly
  referenced as Al-Kahf 18:22 in Kufan numbering), the Later Medinan count marks
  a verse ending; the First Medinan count does not.
- At **`innī fāʿilun dhālika ghadan`** (within the passage commonly referenced
  as Al-Kahf 18:23 in Kufan numbering), the Later Medinan count does not mark a
  verse ending; the First Medinan count does.

Primary working reference: Muhammad Riyaadh Obaray, *Qur’anic Verse Enumeration: Its Study and Transmission: A Simplified Study of the Didactic Poem Nāẓhimāt al-Zuhr* (al-Tanzil Institute, 2021), Surah Al-Kahf, printed pp. 53–54. The work explains the verse-ending classifications and identifies its basis in al-Shāṭibī’s *Nāẓhimat al-Zuhr*, itself based on Abū ʿAmr al-Dānī’s *al-Bayān fī ʿAdd Āy al-Qurʾān*:
https://assets.al-tanzil.co.za/books/quranic-verse-enumeration-nathimat-al-zuhr/quranic-verse-enumeration-nathimat-al-zuhr.pdf

Secondary manuscript context: Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century Banten Qur’ans A.51, W.277 and RAS Arabic 4”, *Indonesia and the Malay World* (2023).

The app asset `medinan_al_kahf.json` records the Al-Kahf source endpoints, including an explicitly unresolved row. This is still a research fixture, not a complete machine-readable numbering dataset. No reader verse numbering, audio, bookmarks, or progress behavior is changed by this commit.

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
