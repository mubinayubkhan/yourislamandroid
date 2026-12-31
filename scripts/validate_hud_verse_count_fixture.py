#!/usr/bin/env python3
"""Validate Hud verse-count boundaries against canonical AlQuran Cloud text.

Only display boundaries are derived. Arabic source text, translation wording,
source Ayah identities and recitation units are never rewritten.
"""
from __future__ import annotations
import argparse, hashlib, json, re, sys, unicodedata, urllib.request
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
FIXTURE=ROOT/"app/src/main/assets/quran/verse-counts/medinan_hud.json"
API_URLS=[
 "https://api.alquran.cloud/v1/surah/11/quran-uthmani",
 "https://alquran.api.islamic.network/v1/surah/11/quran-uthmani",
 "https://alquran.api.alislam.ru/v1/surah/11/quran-uthmani",
]
EXPECTED={"kufan":123,"firstMedinan":122,"laterMedinan":121}

def normalise(text):
 text=unicodedata.normalize("NFKC",text).replace("\u0640","")
 chars=[]
 for ch in text:
  if ch=="\u0670": chars.append("\u0627"); continue
  if unicodedata.category(ch) in {"Mn","Me","Cf"}: continue
  if ch=="\u0671" or ch in {"\u0622","\u0623","\u0625"}: ch="\u0627"
  if ch=="\u0649": ch="\u064A"
  if ch=="\u0621": ch="\u0627"
  if ch=="\u0626": ch="\u064A"
  if ch=="\u0624": ch="\u0648"
  chars.append(ch)
 value=re.sub(r"ا{2,}","ا","".join(chars))
 return re.sub(r"([يو])\1+",r"\1",value)

def tokens(text):
 return re.findall(r"[\u0621-\u063A\u0641-\u064A\u066E-\u06D3\u06FA-\u06FC]+",normalise(text))

def fetch():
 failures=[]
 for url in API_URLS:
  try:
   req=urllib.request.Request(url,headers={"User-Agent":"YourIslam-Hud-Boundary-Validator/1.0","Accept":"application/json"})
   with urllib.request.urlopen(req,timeout=60) as response: payload=json.loads(response.read().decode("utf-8"))
   if payload.get("code")==200 and isinstance(payload.get("data"),dict): return payload["data"],url
   failures.append(f"{url}: unexpected response")
  except Exception as exc: failures.append(f"{url}: {exc}")
 raise RuntimeError("Canonical Hud text unavailable: "+" | ".join(failures))

def flatten(ayahs):
 flat=[]; ends=[]
 for number,ayah in enumerate(ayahs,1):
  if ayah.get("numberInSurah")!=number: raise ValueError(f"Non-sequential source Ayah {number}")
  words=tokens(ayah.get("text",""))
  if not words: raise ValueError(f"Empty source Ayah {number}")
  for i,word in enumerate(words,1):
   flat.append({"wordIndex":len(flat)+1,"word":word,"sourceAyah":number,
                "sourceGlobalAyah":ayah.get("number"),"wordIndexInSourceAyah":i})
  ends.append(len(flat))
 return flat,ends

def locate(flat,phrase,ref):
 needle=tokens(phrase); words=[x["word"] for x in flat]; found=[]
 for start in range(len(words)-len(needle)+1):
  end=start+len(needle)-1
  if words[start:end+1]==needle and flat[start]["sourceAyah"]==ref and flat[end]["sourceAyah"]==ref:
   found.append((start,end))
 if len(found)!=1: raise ValueError(f"Expected one match for {phrase!r} in Kufan reference Ayah 11:{ref}, got {len(found)}")
 start,end=found[0]; result=dict(flat[end])
 result["phraseStartWordIndex"]=flat[start]["wordIndex"]
 result["matchedPhrase"]=phrase
 result["referenceAyahHint"]=ref
 return result

def record(flat,offset,kind,display=None):
 item=flat[offset-1]
 return {"displayAyah":display,"wordIndex":offset,"lastWord":item["word"],
         "sourceAyah":item["sourceAyah"],"sourceGlobalAyah":item["sourceGlobalAyah"],
         "wordIndexInSourceAyah":item["wordIndexInSourceAyah"],"boundaryKind":kind}

def sequence(flat,ends,remove,insert,replace=None):
 removed={ends[n-1] for n in remove}
 offsets=[x for x in ends if x not in removed]
 if replace is not None:
  old=ends[replace["referenceAyah"]-1]
  if old not in offsets: raise ValueError("Replacement target is not a retained Kufan terminal")
  offsets.remove(old)
  offsets.append(replace["wordIndex"])
 if insert is not None:
  if insert["wordIndex"] in ends: raise ValueError("Medinan insertion coincides with a Kufan terminal")
  offsets.append(insert["wordIndex"])
 offsets=sorted(offsets)
 if len(offsets)!=len(set(offsets)): raise ValueError("Duplicate boundary offsets")
 return [record(flat,offset,"medinan_inserted" if offset not in ends else "retained_kufan_terminal",i)
         for i,offset in enumerate(offsets,1)]

def validate(data,surah,source_url):
 if surah.get("number")!=11 or len(surah.get("ayahs",[]))!=123:
  raise ValueError("Canonical API source must be Surah 11 with 123 Kufan Ayahs")
 flat,ends=flatten(surah["ayahs"])
 if len(ends)!=123: raise ValueError("Expected 123 Kufan terminal positions")
 resolved={}
 for item in data["endpoints"]:
  pos=locate(flat,item["matchPhraseArabic"],item["referenceAyah"])
  is_kufan_terminal=pos["wordIndex"]==ends[item["referenceAyah"]-1]
  if item["kufan"]!=is_kufan_terminal:
   raise ValueError(f"Kufan classification disagrees with canonical source at 11:{item['referenceAyah']} phrase {item['matchPhraseArabic']!r}")
  resolved[(item["referenceAyah"],item["matchPhraseArabic"])]=pos
 first_delta=data["countReconciliation"]["firstMedinan"]
 later_delta=data["countReconciliation"]["laterMedinan"]
 first_insert=next(v for (ref,phrase),v in resolved.items() if ref==86 and phrase==next(x["matchPhraseArabic"] for x in data["endpoints"] if x["referenceAyah"]==86))
 later_insert=first_insert
 later_replace=next(v for (ref,phrase),v in resolved.items() if ref==82 and phrase==later_delta["replaceWithPhrase"])
 first=sequence(flat,ends,first_delta["removeKufanEndAfterAyah"],first_insert)
 later=sequence(flat,ends,later_delta["removeKufanEndAfterAyah"],later_insert,
                {"referenceAyah":later_delta["replaceKufanEndAfterAyah"],"wordIndex":later_replace["wordIndex"]})
 kufan=[record(flat,o,"kufan_terminal",i) for i,o in enumerate(ends,1)]
 counts={"kufan":len(kufan),"firstMedinan":len(first),"laterMedinan":len(later)}
 if counts!=EXPECTED: raise ValueError(f"Count mismatch: {counts}")
 # Confirm each disputed endpoint's membership in both Medinan sequences.
 first_offsets={x["wordIndex"] for x in first}
 later_offsets={x["wordIndex"] for x in later}
 for endpoint in data["endpoints"]:
  pos=resolved[(endpoint["referenceAyah"],endpoint["matchPhraseArabic"])]["wordIndex"]
  if (pos in first_offsets)!=endpoint["firstMedinan"]:
   raise ValueError(f"First Medinan endpoint classification mismatch: {endpoint['matchPhraseArabic']}")
  if (pos in later_offsets)!=endpoint["laterMedinan"]:
   raise ValueError(f"Later Medinan endpoint classification mismatch: {endpoint['matchPhraseArabic']}")
 if any(s[-1]["wordIndex"]!=len(flat) for s in (kufan,first,later)): raise ValueError("A sequence does not terminate at the end of the Surah")
 # Check every documented delta is represented by the generated sequences.
 for scheme,seq in (("firstMedinan",first),("laterMedinan",later)):
  if len(seq)!=data["counts"][scheme]: raise ValueError(f"{scheme} total differs from source fixture")
 # Crosswalk intervals retain source Ayah identity; no text is altered.
 all_ends=sorted(set(ends)|{x["wordIndex"] for x in first}|{x["wordIndex"] for x in later})
 cursors={"kufan":0,"firstMedinan":0,"laterMedinan":0}
 endsets={"kufan":ends,"firstMedinan":[x["wordIndex"] for x in first],"laterMedinan":[x["wordIndex"] for x in later]}
 rows=[]; previous=0
 for end in all_ends:
  row={"startWordIndex":previous+1,"endWordIndex":end,
       "sourceGlobalAyahStart":flat[previous]["sourceGlobalAyah"],
       "sourceGlobalAyahEnd":flat[end-1]["sourceGlobalAyah"]}
  for name,values in endsets.items():
   while cursors[name]<len(values) and values[cursors[name]]<end: cursors[name]+=1
   row[name+"Ayah"]=cursors[name]+1
  rows.append(row); previous=end
 if previous!=len(flat): raise ValueError("Crosswalk does not cover the complete Arabic source")
 digest=hashlib.sha256(" ".join(x["word"] for x in flat).encode("utf-8")).hexdigest()
 return {"schemaVersion":1,"status":"generated_validation_artifact_not_runtime_data",
         "surahNumber":11,"surahName":"Hud",
         "source":{"api":source_url,"edition":"quran-uthmani","textSha256":digest},
         "sourceCounts":{"kufan":123,"totalWords":len(flat)},
         "disputedEndpoints":[{"referenceAyah":e["referenceAyah"],"phrase":e["matchPhraseArabic"],
          "firstMedinan":e["firstMedinan"],"laterMedinan":e["laterMedinan"],"kufan":e["kufan"],
          **resolved[(e["referenceAyah"],e["matchPhraseArabic"])]} for e in data["endpoints"]],
         "sequences":{"kufan":kufan,"firstMedinan":first,"laterMedinan":later},
         "crosswalk":{"rowCount":len(rows),"rows":rows},
         "counts":counts,"runtimeReady":False,
         "contentIntegrity":{"arabicSourceUsedVerbatim":True,"translationFetchedOrModified":False,
          "boundaryOnly":True,"sourceAyahAudioUnitsPreserved":True}}

def main():
 parser=argparse.ArgumentParser()
 parser.add_argument("--fetch-api",action="store_true")
 parser.add_argument("--output",type=Path)
 args=parser.parse_args()
 data=json.loads(FIXTURE.read_text(encoding="utf-8"))
 if data.get("surahNumber")!=11 or len(data.get("endpoints",[]))!=7: raise ValueError("Hud fixture must contain seven disputed positions")
 if {key:data["counts"].get(key) for key in EXPECTED}!=EXPECTED: raise ValueError("Hud published totals do not match 123/122/121")
 if args.fetch_api:
  surah,url=fetch(); result=validate(data,surah,url)
  print("Hud canonical source and seven endpoint classifications: PASS")
  print("Counts: Kufan 123 / First Medinan 122 / Later Medinan 121")
  print(f"Canonical Arabic token count: {result['sourceCounts']['totalWords']}")
  print(f"Generated word-boundary crosswalk rows: {result['crosswalk']['rowCount']}")
  print("Arabic and translation wording: untouched; runtimeReady remains false")
  if args.output:
   output=args.output if args.output.is_absolute() else ROOT/args.output
   output.parent.mkdir(parents=True,exist_ok=True)
   output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
   print(f"Generated validation artifact: {output}")
 else: print("Live API validation skipped; pass --fetch-api to run it.")
if __name__=="__main__":
 try: main()
 except Exception as exc:
  print("ERROR:",exc,file=sys.stderr); raise
