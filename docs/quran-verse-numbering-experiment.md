# Experimental Quran verse numbering

## Scope

This branch is an isolated experiment based on `feature/quran-foundation-3.2`.
The production/default reader remains on the existing Kufan numbering. Do not merge
this experiment into the production branch until the verse-boundary data and audio
mapping have been independently checked.

## First comparison fixture: Surah Al-Kahf

The detailed Al-Kahf table is now cross-checked against Muhammad Riyaadh
Obaray's 2023 publication, *The Verse-Terminals: A Simplified Study of the
Nāẓimat al-Zuhr*, printed pp. 47–48. It explicitly distinguishes Madanī
Awwal from Madanī Akhīr and is based on al-Shāṭibī's *Nāẓimat al-Zuhr*, itself
based on Abū ʿAmr al-Dānī's *al-Bayān fī ʿAdd Āy al-Qurʾān*:

https://assets.al-tanzil.co.za/books/the-verse-terminals-nathimah-al-zuhr/the-verse-terminals-nathimah-al-zuhr.pdf

A crucial correction at Kufan reference 18:22:

- After **إِلَّا** (*illā*): Madanī Akhīr counts a verse-terminal; Madanī Awwal
  does not.
- After **قَلِيلًا** (*qalīlan*): both Medinan counts retain a verse-terminal.
  The source's continuation row says this terminal is disregarded by Makkī,
  Shāmī, Baṣrī and Kūfī.
- Therefore the earlier comparison screen, which treated the complete phrase
  **إِلَّا قَلِيلًا** as a Later-Medinan-only terminal, was inaccurate. The UI
  has been corrected to show the two successive terminal positions separately.

At Kufan reference 18:23, the First Medinan and Kufan counts mark an ending
after **غَدًا**, while the Later Medinan count does not.

The same source table records the remaining disputed Al-Kahf positions in the
fixture. Its chapter totals are 105 for each Medinan count and 110 for Kufan.
An independent manuscript study by Ervan Nurtawab, “Qur’anic readings and verse
divisions in 18th-century Banten Qur’ans A.51, W.277 and RAS Arabic 4,”
*Indonesia and the Malay World* 51(150) (2023), provides additional context:

https://doi.org/10.1080/13639811.2023.2213588

The fixture is still a research-stage list of disputed terminals, not a
complete 105-terminal sequence. Its runtimeReady flag remains false. The
confirmed disputed endpoints are source-labelled and the previous ambiguous
entry after mā yaʿlamuhum has been replaced by the two explicit boundaries
after illā and qalīlan.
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

- Map each disputed Arabic endpoint to the canonical AlQuran Cloud Kufan Ayah
  and exact word offset, not merely to a repeated Arabic token.
- Build the complete ordered terminal sequence for both Medinan counts by
  combining the shared terminals with the sourced differences.
- Validate the resulting sequence totals (105 each), monotonic word offsets,
  uniqueness, first/last boundaries, and exact source-text matches.
- Keep the Kufan reader, audio, bookmarks and reading progress unchanged until
  the complete data and playback mapping have been independently tested.
