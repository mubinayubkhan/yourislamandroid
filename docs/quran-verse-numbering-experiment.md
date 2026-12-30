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

### Primary-source reconciliation at 18:23

The apparent disagreement about **إِنِّي فَاعِلٌ ذَٰلِكَ غَدًا** is resolved
by the detailed summary of al-Dānī's Al-Kahf discussion in Ervan Nurtawab's
peer-reviewed 2023 study. It states that only the Later Medinan (Medinan II)
system omits this terminal; First Medinan, Meccan, Kufan, Damascene and Basran
count it. This agrees with the comparative table in Obaray's 2023
*The Verse-Terminals*.

The same study explicitly reports the 18:22 distinction: only Later Medinan
counts the complete phrase **مَا يَعْلَمُهُمْ إِلَّا قَلِيل** as a terminal.
Thus the two experimental examples are consistent with the scholarly
cross-check:

- After **مَا يَعْلَمُهُمْ إِلَّا قَلِيل**: First Medinan no; Later Medinan yes;
  Kufan yes.
- After **إِنِّي فَاعِلٌ ذَٰلِكَ غَدًا**: First Medinan yes; Later Medinan no;
  Kufan yes.

The digitised Al-Dānī text is available through Usul.ai, edited by Ghānim
Qaddūrī al-Ḥamad (Kuwait, 1994). The Al-Kahf section is in the printed
edition pp. 179–180. Nurtawab's article is the explicit modern cross-check
for the classification of these disputed endpoints.

Sources:
- Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century
  Banten Qur’ans A.51, W.277 and RAS Arabic 4,” *Indonesia and the Malay World*
  51(150) (2023), 119–142, especially the summary of al-Dānī's Al-Kahf
  discussion: https://doi.org/10.1080/13639811.2023.2213588
- Abū ʿAmr al-Dānī, *Al-Bayān fī ʿadd āy al-Qurʾān*, ed. Ghānim Qaddūrī
  al-Ḥamad (Kuwait, 1994), pp. 179–180:
  https://usul.ai/t/bayan-fi-cadd-ayy-quran/221
- Muhammad Riyaadh Obaray, *The Verse-Terminals: A Simplified Study of the
  Nāẓimat al-Zuhr* (al-Tanzil Institute, 2023), pp. 47–48:
  https://assets.al-tanzil.co.za/books/the-verse-terminals-nathimah-al-zuhr/the-verse-terminals-nathimah-al-zuhr.pdf

### A fuller comparative source for the Al-Kahf difference list

A second al-Tanzil publication is especially useful for the next stage:
Muhammad Riyaadh Obaray, *Qur’anic Verse Enumeration: Its Study and
Transmission: A Commentary of the didactic poem al-Kāmil* (2021), pp. 61–63.
Its Al-Kahf mnemonic and commentary enumerate the disputed word-end positions,
identify which counting traditions accept each position, and conclude that
there are eleven places of disagreement in the sūrah. This is a stronger
working source for reconstructing the delta between the Kufan sequence and
the two Medinan sequences than treating the fixture as an isolated collection
of examples.

The commentary explicitly confirms:
- **هُدًى** at Kufan reference 18:13 is counted by the Hijazi and Iraqi systems;
  the Damascene system does not count it.
- **قَلِيلٌ** at 18:22 is counted only by Later Medinan.
- **غَدًا** at 18:23 is not counted by Later Medinan; the other listed systems
  count it.
- **زَرْعًا** at 18:32 is counted by Damascene, Iraqi and Later Medinan, but not
  First Medinan or Meccan.
- **أَبَدًا** at 18:35 is counted by First Medinan, Meccan and Iraqi, but not
  Later Medinan or Damascene.
- The first **سَبَبًا** at 18:84 follows the same pattern as **زَرْعًا**.
- The three later **سَبَبًا** occurrences at 18:85, 18:89 and 18:92 are counted
  only by the Iraqi system among the systems discussed in that passage.
- **عِنْدَهَا قَوْمًا** at 18:86 is counted by Basran, Meccan, Damascene and
  First Medinan, but not Later Medinan or Kufan.
- **أَعْمَالًا** at 18:103 is counted by Damascene and Iraqi, but not Hijazi.

The publication's sigla and its grouping of the regional systems must be
preserved when translating classifications into our explicit First Medinan,
Later Medinan and Kufan booleans. In particular, “Iraqi” must not be casually
treated as a synonym for Kufan without checking the book's sigla key.

Source:
https://assets.al-tanzil.co.za/books/quranic-verse-enumeration-al-kamil-commentary/quranic-verse-enumeration-al-kamil-commentary.pdf
The searchable text locates the Al-Kahf section at pp. 61–63 (PDF text lines
1195–1240). The source itself says the mnemonic summarises contentious
verse-ends; it does not print all 105 shared boundaries.

This suggests a controlled reconstruction method: begin with the exact
110 Kufan verse-terminal positions from the canonical source text, then apply
only the documented additions and omissions from the complete eleven-position
Al-Kahf difference list. The resulting First and Later Medinan sequences must
still be checked against the original Arabic source and independently counted
to 105 before being accepted. No inferred sequence is runtime-ready yet.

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


## Source reconciliation update — 28 December 2026

A direct reinspection of Obaray's 2021 *Qur’anic Verse Enumeration: Its Study
and Transmission* (printed pp. 61–64; PDF pp. 68–71) exposed a conflict with
the earlier provisional fixture at Kufan reference 18:13. The commentary says
the terminal after **هُدًى** is counted by al-Ḥijāzī and al-ʿIrāqī, and is not
counted by al-Shāmī. Its detailed classification does not list either
Medinan count. The fixture's previous First Medinan = true and Later Medinan
= true flags are therefore withdrawn and provisionally set to false pending
full sigla reconciliation. Kufan remains true as the Iraqi count represented
in this comparison, subject to checking the book's sigla key.

This is an important correction: the 2021 commentary explicitly enumerates
eleven places of disagreement in Al-Kahf and provides prose commentary for
each. It confirms the classifications for 18:22, 18:23, 18:32, 18:35, 18:84,
18:85, 18:89, 18:92, 18:86 and 18:103. The exact source statements are now
recorded against the PDF's pp. 68–71 (printed pp. 61–64). The full boundary
sequence still cannot be derived from these eleven differences alone without
the baseline list of shared terminals.

The canonical AlQuran Cloud endpoint is confirmed by its API documentation:
GET https://api.alquran.cloud/v1/surah/18/editions/quran-uthmani,en.sahih
returns two edition objects with an ayahs array; each Arabic Ayah carries a
global number, numberInSurah and text. The live API endpoint itself was not
retrievable in this research environment. API contract reference:
https://legacy.alquran.cloud/api

No runtime data or reader/audio code has been changed. The fixture remains
runtimeReady=false.


## Critical correction and arithmetic hold — 28 December 2026

Reinspection of Nurtawab (2023), pp. 130–132, corrects two fixture values and
withdraws the provisional correction made for 18:13. The article explicitly
states that 18:13 (after *wa-zidnāhum hudan*) is counted by both Medinan
traditions, Meccan, Kufan and Basran; only Damascene omits it. Therefore both
Medinan flags at 18:13 are true. At 18:22, the terminal after the complete
phrase *mā yaʿlamuhum illā qalīl* is counted only by Later Medinan; Kufan does
not count it. The fixture's Kufan flag at 18:22 is therefore false.

The source's complete eleven-point summary now exposes a non-trivial count
reconciliation issue. Applying the listed boundary differences to the 110
Kufan count gives 105 for First Medinan, but a preliminary application gives
106 for Later Medinan, whereas al-Dānī's reported chapter total is 105. This
is not safe to paper over by inventing an extra omission. It may reflect an
interpretation or transcription issue in one of the classifications, or a
boundary not yet mapped correctly. We therefore explicitly block sequence
generation until the complete Arabic list in al-Dānī pp. 179–180 is transcribed
and reconciled position by position.

Nurtawab also notes five apparent fawāṣil in Al-Kahf that are not counted as
verse endings by the recognised conventions (p. 132): 18:2 after
*baʾsan shadīdan*; 18:15 after *bi-sulṭān bayyin*; 18:21 after
*ʿalayhim bunyānan*; 18:22 after *mirāʾan ẓāhiran*; and 18:33 after
*wa-lam taẓlim minhu shayʾan*. These are useful negative controls for the
word-offset validator; they must not accidentally become terminal positions.

Source: Ervan Nurtawab (2023), *Indonesia and the Malay World* 51(150),
pp. 130–132, DOI 10.1080/13639811.2023.2213588.
https://repository.metrouniv.ac.id/id/eprint/8434/1/Nurtawab_Verse%20markers%20in%2018th%20C%20Banten%20Qurans_23812.pdf

No production reader/audio code changed. runtimeReady remains false.


## Reconciliation of the Al-Kahf count delta

The apparent Later Medinan 106-count problem was caused by a bad baseline
assumption in the experimental notes: the Kufan count does **not** include the
18:22 terminal after *mā yaʿlamuhum illā qalīl*. This is explicitly a
Later-Medinan-only ending in al-Dānī (p. 89) and the detailed al-Kāmil
commentary (printed pp. 61–63). The 18:13 collective sigla also needed careful
reading: al-Ḥijāzī means First Medinan + Later Medinan + Meccan, and al-ʿIrāqī
means Kufan + Basran. Those collective groups are not synonyms for a single
count. The sigla key is printed in Obaray 2021, pp. 38–40.

The resulting arithmetic is now consistent:

- First Medinan: start with 110 Kufan endings; omit the six Kufan endings at
  18:32, 18:84, 18:85, 18:89, 18:92 and 18:103; add its distinct ending at
  18:86. Result: 105.
- Later Medinan: start with 110 Kufan endings; omit the six Kufan endings at
  18:23, 18:35, 18:85, 18:89, 18:92 and 18:103; add its distinct ending at
  18:22. Result: 105.

The 18:22 Kufan flag has been corrected to false in the fixture. This resolves
the count-delta discrepancy without inventing a missing terminal. It does not
yet provide the complete word-offset sequence: each of the 110 reference
endings and the two Medinan-only additions still needs exact mapping to the
canonical Arabic text, and the six omissions must be applied against verified
reference positions.

Primary references:
- Abū ʿAmr al-Dānī, *Al-Bayān fī ʿadd āy al-Qurʾān*, pp. 89, 102–103, 105,
  and the Al-Kahf chapter (printed p. 122):
  https://qurangallery.com/maktabah/book/5542/p/1
- Muhammad Riyaadh Obaray, *Qur’anic Verse Enumeration: Its Study and
  Transmission*, sigla key pp. 38–40 and Al-Kahf pp. 61–63:
  https://assets.al-tanzil.co.za/books/quranic-verse-enumeration-al-kamil-commentary/quranic-verse-enumeration-al-kamil-commentary.pdf

The fixture remains runtimeReady=false pending canonical word-offset mapping.


## Boundary data implementation — 28 December 2026

The source-backed Al-Kahf delta has now been materialised into ordered word
boundaries and checked against the canonical AlQuran Cloud Uthmani text.

### Reconciled source classifications

Nurtawab (2023), pp. 130–132, summarises al-Dani's eleven disputed positions
and gives the chapter totals: Medinan I 105, Medinan II 105, Meccan 105,
Damascene 106, Kufan 110 and Basran 111. Its classification is encoded in
`medinan_al_kahf.json`. The five non-terminal fawasil identified by al-Dani
are also recorded as negative controls.

The Obaray (2021) sigla key, pp. 38–40, is retained explicitly: al-Ḥijāzī
groups both Medinan counts with Meccan; al-ʿIrāqī groups Kufan with Basran.
Neither collective siglum is treated as an individual count.

### Word-offset sequence generation

The validator fetches
`https://api.alquran.cloud/v1/surah/18/quran-uthmani`, checks the 110 source
Ayahs, tokenises the 1,584 Arabic words, and resolves each of the eleven
disputed phrases within its Kufan reference Ayah. It also verifies that
Kufan-counted disputed phrases coincide with their source Ayah endings and
that the two Medinan-only phrases do not.

The derived operations are:

- First Medinan: remove Kufan terminal positions after 18:32, 18:84, 18:85,
  18:89, 18:92 and 18:103; insert a boundary after **وَوَجَدَ عِنْدَهَا قَوْمًا**
  at 18:86. Result: 105.
- Later Medinan: remove Kufan terminal positions after 18:23, 18:35, 18:85,
  18:89, 18:92 and 18:103; insert a boundary after
  **مَا يَعْلَمُهُمْ إِلَّا قَلِيل** at 18:22. Result: 105.

The five apparent-but-not-counted fawasil are checked as negative controls:
18:2, 18:15, 18:21, 18:22 and 18:33.

### Committed data

`app/src/main/assets/quran/verse-counts/medinan_al_kahf_boundaries.json`
contains both 105-entry sequences as 1-based cumulative word-end offsets and
the corresponding AlQuran Cloud global Ayah ID for each ending. The canonical
source text digest is
`665fc157f2bc9c16ddb17091aa485a97dae54d5cc04cbdd6ae72971d522c1db9`.

The generated validation artifact is more verbose and includes each boundary's
source Ayah, global Ayah ID, word index within the source Ayah, disputed phrase
matches, and negative-control results. The GitHub Actions workflow uploads it
as `Al-Kahf-Medinan-Boundary-Validation`.

### Audio and reader integration hold

The two inserted boundaries split an existing Kufan audio Ayah:
- First Medinan inserts inside global Ayah 2226 (18:86).
- Later Medinan inserts inside global Ayah 2162 (18:22).

Consequently, the existing per-Ayah recitation cannot be naively mapped to
each newly displayed segment: replaying the same global Ayah for both segments
would repeat audio, while assigning it to only one segment would omit audio
from the other. This research data therefore remains `runtimeReady=false`.
Before enabling it in the reader, the UI must clearly distinguish displayed
verse boundaries from source-Ayah audio units, and a deliberate playback
behaviour must be chosen. Existing Kufan reading, audio, bookmarks and progress
remain untouched.

### Validation status

- 110 canonical Kufan source Ayahs: verified.
- 1,584 canonical Arabic word tokens: verified.
- Eleven disputed endpoints: exact phrase mapping verified.
- Five negative controls: verified.
- First Medinan sequence: 105 unique, ordered boundaries.
- Later Medinan sequence: 105 unique, ordered boundaries.
- Committed offsets and global Ayah mappings: checked against live API text.
- Production reader/audio integration: not started.


## Unified Al-Kahf numbering crosswalk — 30 December 2026

The validator now generates a unified word-range crosswalk for all three
numbering traditions. This is generated from the same canonical 1,584-word
Uthmani source stream and the three ordered terminal sequences; it does not
change the app's runtime data or reader behaviour.

The generated crosswalk is included in the GitHub Actions artifact
`Al-Kahf-Medinan-Boundary-Validation`. Each row represents a contiguous
word interval over which all three displayed Ayah numbers remain stable. A
row records the 1-based start/end word indexes, the source AlQuran Cloud
global Ayah ID, and the displayed Kufan, First Medinan and Later Medinan
Ayah numbers.

### Verification of generated crosswalk

The successful workflow run for commit
`91f51d3372bbbc269689d747304e992bc41b5b55` generated 112 crosswalk rows.
Independent inspection of the artifact confirmed:

- Coverage begins at word 1 and ends at word 1,584.
- Adjacent rows meet exactly: each next row starts one word after the
  previous row ends; there are no gaps or overlaps.
- All 1,584 words are covered exactly once.
- Every row maps to one canonical source global Ayah ID.
- The displayed labels form complete consecutive sequences: Kufan 1–110,
  First Medinan 1–105 and Later Medinan 1–105.
- The five negative controls remain validated.
- The two Medinan sequences retain their distinct boundary positions,
  including the First Medinan split within source Ayah 18:86 and the
  Later Medinan-only ending within source Ayah 18:22.

The 112 rows are atomic comparison intervals, not a claim that any tradition
has 112 Ayahs. Where all three traditions share a boundary, the interval
usually corresponds to one full source Ayah. Where a tradition adds or omits
a terminal, the crosswalk subdivides the source stream so the three displayed
numbers can be compared word by word.

The generated artifact reports 110 / 105 / 105 Ayah counts and remains
explicitly marked `runtimeReady=false`. The crosswalk is a research and
verification aid only. It must not be consumed by the production reader until
the word-boundary data, source mapping, and audio behaviour have passed the
remaining independent review.


## Independent source audit of the eleven Al-Kahf differences — 30 December 2026

The eleven endpoint classifications in the fixture have now been checked
against the digitised Al-Kahf chapter entry in al-Dānī's *Al-Bayān* (1994,
printed pp. 179–180) and Nurtawab's independent 2023 scholarly summary
(pp. 130–132). The classifications below use Medinan I = First Medinan and
Medinan II = Later Medinan. “Reference 18:n” is the Kufan verse locator used
to find the phrase in the canonical source stream; it does not assert that
every listed phrase is itself a Kufan terminal.

| Kufan reference locator | Endpoint phrase | First Medinan | Later Medinan | Kufan |
|---|---|---:|---:|---:|
| 18:13 | وَزِدْنَاهُمْ هُدًى | Yes | Yes | Yes |
| 18:22 | مَا يَعْلَمُهُمْ إِلَّا قَلِيل | No | Yes | No |
| 18:23 | إِنِّي فَاعِلٌ ذَٰلِكَ غَدًا | Yes | No | Yes |
| 18:32 | وَجَعَلْنَا بَيْنَهُمَا زَرْعًا | No | Yes | Yes |
| 18:35 | أَنْ تَبِيدَ هَٰذِهِ أَبَدًا | Yes | No | Yes |
| 18:84 | مِنْ كُلِّ شَيْءٍ سَبَبًا | No | Yes | Yes |
| 18:85 | فَأَتْبَعَ سَبَبًا | No | No | Yes |
| 18:86 | عِنْدَهَا قَوْمًا | Yes | No | No |
| 18:89 | ثُمَّ أَتْبَعَ سَبَبًا | No | No | Yes |
| 18:92 | ثُمَّ أَتْبَعَ سَبَبًا | No | No | Yes |
| 18:103 | بِالْأَخْسَرِينَ أَعْمَالًا | No | No | Yes |

This matches Nurtawab's point-by-point summary:
- 18:13 is counted by both Medinan counts; only Damascene omits it.
- 18:22 is counted only by Later Medinan.
- 18:23 is omitted only by Later Medinan.
- 18:32 and 18:84 are omitted by First Medinan (and Meccan), but counted
  by Later Medinan and Kufan.
- 18:35 is omitted by Later Medinan (and Damascene), but counted by First
  Medinan and Kufan.
- The three *sabab* endings at 18:85, 18:89 and 18:92 are counted by Kufan
  and Basran, and omitted by both Medinan counts.
- 18:86 is counted by First Medinan but omitted by Later Medinan and Kufan.
- 18:103 is omitted by both Medinan counts and counted by Kufan.

The same article confirms the five negative controls at 18:2, 18:15, 18:21,
18:22 and 18:33: these resemble verse-ending phrases but are not counted as
terminals in the recognised conventions. The validator checks that none is
promoted to a boundary.

### Interpretation and limits

Al-Dānī's chapter entry reports 105 verses for both Medinan counts, 110 for
Kufan, 106 for Damascene and 111 for Basran. Nurtawab explicitly notes that
al-Dānī follows Medinan II and summarises the eleven disputed positions.
This is strong independent support for the target three-way delta used here.

The crosswalk's 1,584 word indexes are offsets in the token stream produced
from the canonical AlQuran Cloud `quran-uthmani` edition by this project's
whitespace/token normaliser. They are implementation coordinates, not a
claim that the project's token count reproduces al-Dānī's separately reported
chapter word count. The SHA-256 digest, exact phrase matches, source-Ayah
identities and boundary arrays bind the offsets to the exact API text used.
Any future change of edition or tokenisation must regenerate and revalidate
the offsets; the indexes must never be transferred by verse number alone.

The two inserted Medinan boundaries are internal to source audio Ayahs:
First Medinan splits source global Ayah 2226 at 18:86, and Later Medinan
splits source global Ayah 2162 at 18:22. The crosswalk correctly preserves
both source identities across their split intervals. This validates the
display-number mapping; it does not solve how an individual split segment
should be recited. Audio policy remains a separate design and verification
gate, and `runtimeReady=false` remains mandatory.

Sources:
- Abū ʿAmr al-Dānī, *Al-Bayān fī ʿadd āy al-Qurʾān*, ed. Ghānim Qaddūrī
  al-Ḥamad (1994), Al-Kahf pp. 179–180 and the discussion of unique endings
  on pp. 89, 102–105:
  https://qurangallery.com/maktabah/book/5542/p/1
- Ervan Nurtawab, “Qur’anic readings and verse divisions in 18th-century
  Banten Qur’ans A.51, W.277 and RAS Arabic 4,” *Indonesia and the Malay World*
  51(150) (2023), pp. 130–132:
  https://doi.org/10.1080/13639811.2023.2213588
- Muhammad Riyaadh Obaray, *Qur’anic Verse Enumeration: Its Study and
  Transmission: A Commentary of al-Kāmil* (2021), sigla key pp. 38–40 and
  Al-Kahf pp. 61–64:
  https://al-tanzil.co.za/quranic-verse-enumeration-al-kamil-commentary/
