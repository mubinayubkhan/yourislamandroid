# Experimental Quran verse numbering

## Scope

This branch is an isolated experiment based on `feature/quran-foundation-3.2`.
The production/default reader remains on the existing Kufan numbering. Do not merge
this experiment into the production branch until the verse-boundary data and audio
mapping have been independently checked.

## First comparison fixture: Surah Al-Kahf

The research fixture records source-checked disputed terminals for Al-Kahf.
Muhammad Riyaadh Obaray's 2023 *The Verse-Terminals: A Simplified Study of the
Nāẓimat al-Zuhr*, printed pp. 47–48, provides a detailed comparative table:
https://assets.al-tanzil.co.za/books/the-verse-terminals-nathimah-al-zuhr/the-verse-terminals-nathimah-al-zuhr.pdf

### Correction at Kufan reference 18:22

A source reconciliation found that the earlier experimental UI had split the
phrase **مَا يَعْلَمُهُمْ إِلَّا قَلِيل** into two supposed terminal positions.
That split is not supported by the classical-source cross-check.

Abū ʿAmr al-Dānī's *Al-Bayān fī ʿadd āy al-Qurʾān* identifies
**مَا يَعْلَمُهُمْ إِلَّا قَلِيل** as a verse-terminal counted by the Later
Medinan system. The independent study by Ervan Nurtawab (2023) likewise
summarises the difference at Kufan reference 18:22 as the complete phrase
*mā yaʿlamuhum illā qalīl*, counted only by Medinan II / Later Medinan.
Accordingly, the corrected classification is:

- After the complete phrase **مَا يَعْلَمُهُمْ إِلَّا قَلِيل**: First Medinan does
  not count it; Later Medinan counts it; Kufan counts it.
- There is no separate Later-Medinan-only terminal after **إِلَّا** in this
  fixture. The earlier example asserting that was removed.

Sources:
- Abū ʿAmr al-Dānī, *Al-Bayān fī ʿadd āy al-Qurʾān*, ed. Ghānim Qaddūrī
  al-Ḥamad (Kuwait, 1994), Al-Kahf discussion, pp. 179–180:
  https://usul.ai/t/bayan-fi-cadd-ayy-quran/221
- Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century
  Banten Qur’ans A.51, W.277 and RAS Arabic 4,” *Indonesia and the Malay World*
  51(150) (2023), 119–142:
  https://doi.org/10.1080/13639811.2023.2213588
- Obaray, *The Verse-Terminals*, pp. 47–48, as a comparative secondary source.

At Kufan reference 18:23, the First Medinan and Kufan counts mark an ending
after **غَدًا**, while the Later Medinan count does not.

### Primary-source reconciliation still open at 18:23

The digitised text of al-Dānī's *Al-Bayān* is now available through Usul.ai:
https://usul.ai/ar/t/bayan-fi-cadd-ayy-quran

Its comparative chapters explicitly identify the complete phrase
**مَا يَعْلَمُهُمْ إِلَّا قَلِيل** as a terminal unique to the Later Medinan
count. This is a direct primary-source confirmation of the corrected 18:22
classification above.

The same comparative discussion lists **ذَٰلِكَ غَدًا** among Al-Kahf
terminals in an omission section. The scope of that section must be read
against its surrounding headings and the editor's apparatus before assigning
the omission to First Medinan, Later Medinan, or both. This is not yet
reconciled with the 2023 *Verse-Terminals* table, which assigns the ending
after **غَدًا** to First Medinan and Kufan, but not Later Medinan.

Therefore, the 18:23 example is retained as a provisional secondary-source
illustration only. It is not accepted as a validated endpoint for sequence
generation. No complete First/Later Medinan sequence may be derived from
this point until the discrepancy is resolved from the primary text and an
independent scholarly cross-check.

The chapter totals reported in the sources are 105 for each Medinan count and
110 for Kufan. The fixture remains a research-stage list of disputed terminals,
not a complete 105-terminal sequence. Its `runtimeReady` flag remains false.

## Implementation safeguards

1. Keep existing AlQuran Cloud global Ayah IDs as stable internal identities.
2. Treat displayed verse numbers as a separate, selectable numbering layer.
3. Do not merge or split displayed Ayahs until exact word-level boundaries have
   been validated for every affected Surah.
4. Preserve existing audio edition IDs and playback code. A displayed segment
   spanning multiple source Ayahs must not silently play only one source Ayah.
5. Keep bookmarks and reading-resume references tied to stable source Ayah IDs,
   not to a numbering scheme's display number.
6. Keep the Kufan count as the default. This branch is for comparison and testing.

## Next validation steps

- Map each disputed Arabic endpoint to the canonical AlQuran Cloud Kufan Ayah
  and exact word offset, not merely to a repeated Arabic token.
- Reconcile every disputed terminal against the classical source and scholarly
  studies before deriving a complete ordered sequence.
- Build both complete Medinan terminal sequences only after all shared and
  differing boundaries have documentary support.
- Validate totals (105 each), monotonic word offsets, uniqueness, first/last
  boundaries, and exact source-text matches.
- Keep the Kufan reader, audio, bookmarks and reading progress unchanged until
  the complete data and playback mapping have been independently tested.
