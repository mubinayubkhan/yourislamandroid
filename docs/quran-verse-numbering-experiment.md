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

Source: Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century
Banten Qur’ans A.51, W.277 and RAS Arabic 4”, *Indonesia and the Malay World*
(2023), discussion of Surah Al-Kahf:
https://repository.metrouniv.ac.id/id/eprint/8434/1/Nurtawab_Verse%20markers%20in%2018th%20C%20Banten%20Qurans_23812.pdf

This is a research fixture, not yet a complete machine-readable numbering
dataset. No app verse numbering is changed by this commit.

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
