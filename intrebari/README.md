# Baza de întrebări – Movie Trivia

Toate întrebările au **4 variante de răspuns**, dintre care una singură e corectă.
Aplicația nu alege întrebări la întâmplare: le joacă în **quiz-uri fixe** de câte 10 întrebări.

- [`questions.json`](questions.json) – toată banca de întrebări (1078), validată și combinată din `surse/`;
- [`quizzes_plan.json`](quizzes_plan.json) – planul celor 103 quiz-uri: ID, titlu, descriere, categorii și ID-urile celor 10 întrebări, în ordinea din joc;
- `Aplicatie/app/src/main/assets/quizzes.json` – fișierul pentru aplicație, generat din bancă și din plan.

## Surse

| Sursă | Rol | Întrebări | Licență |
|---|---|---|---|
| Întrebări originale (`surse/original_*.json`) | bază principală | 858 | scrise pentru proiect, fără restricții |
| Open Trivia Database (`surse/opentdb_ro.json`) | supliment | 220 | CC BY-SA 4.0, traduse și adaptate |

**Întrebările originale** sunt scrise special pentru acest proiect. Conțin doar fapte cunoscute și verificabile:

| Fișier | Tip de întrebare | Întrebări |
|---|---|---|
| `original_actiune/comedie/horror/sf/drama.json` | întrebări pe gen: distribuție, regizori, premii Oscar, replici, locuri și detalii din filme | 270 |
| `original_descrieri.json` | recunoști filmul după o scurtă descriere a acțiunii | 126 |
| `original_distributie.json` | recunoști filmul după 5–7 actori din distribuție (sau din vocile filmelor de animație) | 125 |
| `original_replici.json` | completezi replica unui personaj; se dau personajul, filmul și primele ~80% din replică | 130 |
| `original_generale.json` | întrebări generale despre filme: premii, personaje, locuri, culise; și filmele Disney cu actori | 130 |
| `original_oscar.json` | povești, personaje și actori din filme premiate cu Oscar; premiul alege filmul, dar nu este întrebarea | 47 |
| `original_disney.json` | prințesele, eroinele și răufăcătorii din animațiile Disney | 20 |
| `original_aventura.json` | filme cu pirați și corăbii | 10 |

Replicile rămân în engleză, limba în care au fost spuse în film; restul textului este în română.
Descrierile, listele de actori și replicile au fost verificate să nu dea de gol răspunsul altor întrebări din bancă.

**Open Trivia Database** ([opentdb.com](https://opentdb.com)) pune la dispoziție întrebări sub licența
[Creative Commons Attribution-ShareAlike 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
Din categoria *Entertainment: Film* au fost descărcate toate cele 250 de întrebări cu variante (`raw/opentdb/film_multiple.json`). Dintre ele au fost păstrate 220. Au fost excluse 30:
- 25 care repetau întrebări deja existente în bancă (aceeași întrebare sau același răspuns cerut altfel);
- 5 care nu erau despre filme de cinema (un serial TV, YouTube, un termen despre clișee, prima imagine în mișcare).

Cele păstrate au fost traduse în română și adaptate. Unele variante greșite, ambigue sau cu nume inventate au fost înlocuite, iar unele formulări au fost clarificate.
Fiecare întrebare tradusă păstrează textul original în engleză (câmpul `en`) și poziția din fișierul brut (`opentdb_index`).

Licența CC BY-SA cere două lucruri:
1. **Atribuire în aplicație**. De exemplu, în ecranul de setări sau „Despre”:
   > Unele întrebări provin din Open Trivia Database (opentdb.com) și sunt folosite sub licența CC BY-SA 4.0. Au fost traduse în română și adaptate.
2. **Aceeași licență pentru întrebările adaptate**. Întrebările cu `"source": "opentdb"` rămân sub CC BY-SA 4.0.

Nu se folosesc: **Sporcle** (termenii site-ului interzic copierea conținutului) și **Wikidata** (renunțat la cerere).

## Quiz-uri și categorii

Cele 103 quiz-uri folosesc 1030 dintre cele 1078 de întrebări; fiecare întrebare apare într-un singur quiz.
Un quiz face parte din 1–3 categorii (de exemplu, „Anii ’90 în comedie” este și la Comedie, și la Decenii).
Categoria **General** nu apare în plan: lista ei cuprinde toate quiz-urile.

| Categorie | Quiz-uri |
|---|---|
| Acțiune / Aventură / Comedie / Dramă / Horror / SF | 17 / 8 / 19 / 21 / 12 / 14 |
| Actori / Oscar / Disney / Decenii | 22 / 5 / 7 / 39 |

La alcătuirea quiz-urilor, întrebările care s-ar da de gol una pe alta (de exemplu, o întrebare al cărei răspuns apare în textul alteia) au fost puse în quiz-uri diferite.

Dificultatea unui quiz vine din suma dificultăților celor 10 întrebări: până la 15 → 1 (ușor), până la 18 → 2 (mediu), peste → 3 (greu). Acum sunt 23 de quiz-uri ușoare, 54 medii și 26 grele.

Banca întreagă: 1078 de întrebări. Dificultate: 1 (ușor) = 410, 2 (mediu) = 557, 3 (greu) = 111. Pentru OpenTDB: easy = 1, medium = 2, hard = 3.

## Formatul fișierului pentru aplicație

```json
{
 "version": 3,
 "quizzes": [
  {"id": "action-description-1", "title": "Ghicește filmul de acțiune",
   "description": "Citește povestea pe scurt și recunoaște filmul.",
   "categories": ["action"], "difficulty": 1,
   "questions": [
    {"text": "Despre ce film este vorba? Un polițist din New York ...",
     "options": ["Lethal Weapon", "Under Siege", "Die Hard", "Speed"],
     "correctIndex": 2, "difficulty": 1, "source": "original"}
   ]}
 ]
}
```

Fiecare quiz are exact 10 întrebări; aplicația respinge fișierul dacă un quiz are alt număr de întrebări, o categorie necunoscută sau un ID repetat.
Poziția răspunsului corect (`correctIndex`) e amestecată determinist, pe baza textului întrebării.
Așa, rularea repetată dă același fișier, iar o schimbare nu le mută pe celelalte. În joc, variantele se amestecă din nou la fiecare partidă.

## Structura folderului

```
intrebari/
├── questions.json            ← toată banca de întrebări (generat)
├── quizzes_plan.json         ← planul quiz-urilor: titluri, categorii și ID-urile întrebărilor
├── surse/
│   ├── original_actiune.json   original_comedie.json   original_horror.json
│   ├── original_sf.json        original_drama.json
│   ├── original_descrieri.json original_distributie.json
│   ├── original_replici.json   original_generale.json
│   ├── original_oscar.json     original_disney.json     original_aventura.json
│   └── opentdb_ro.json       ← traducerile OpenTDB, cu textul original
├── raw/opentdb/film_multiple.json   ← descărcarea brută OpenTDB (engleză)
└── scripts/
    ├── fetch_opentdb.py      ← descarcă întrebările OpenTDB
    ├── merge_questions.py    ← validează, combină și scrie questions.json
    └── build_quizzes.py      ← verifică planul și scrie quizzes.json pentru aplicație
```

## Cum adaugi întrebări sau quiz-uri și regenerezi fișierele

1. Adaugi o linie într-un fișier `surse/original_*.json`, cu un ID nou, unic (prefixul fișierului și trei cifre):
   ```json
   {"id": "hor-062", "text": "...?", "correct": "...", "wrong": ["...", "...", "..."], "genre": "Horror", "year": 1999, "actor": null, "difficulty": 2}
   ```
   `genre` este unul dintre: `Acțiune`, `Comedie`, `Horror`, `SF`, `Dramă`. Prefixele: `act`, `com`, `dra`, `hor`, `sf`, `des`, `dis`, `rep`, `gen`, `osc`, `dsn`, `ave`, `otd`.
2. Rulezi din folderul `intrebari`:
   ```powershell
   python -I scripts/merge_questions.py surse questions.json
   ```
   Scriptul oprește generarea dacă găsește o problemă: un ID lipsă sau repetat, o variantă lipsă, variante duplicate, un gen necunoscut sau o întrebare repetată.
3. Pui întrebarea într-un quiz din `quizzes_plan.json` (fiecare quiz are exact 10 ID-uri) sau adaugi un quiz nou, cu ID, titlu, descriere și 1–3 categorii dintre `action`, `adventure`, `comedy`, `drama`, `horror`, `scifi`, `actors`, `oscar`, `disney`, `decades`.
4. Crești `VERSION` din `scripts/build_quizzes.py` și generezi fișierul aplicației:
   ```powershell
   python -I scripts/build_quizzes.py surse quizzes_plan.json ../Aplicatie/app/src/main/assets/quizzes.json
   ```
   Scriptul se oprește dacă un quiz nu are 10 întrebări, dacă o întrebare lipsește din surse sau apare în două quiz-uri, dacă o categorie nu există ori dacă un ID de quiz se repetă. La final afișează câte quiz-uri are fiecare categorie. Aplicația reîncarcă quiz-urile doar când versiunea din fișier e mai mare decât cea încărcată deja.

Pentru a descărca din nou întrebările OpenTDB, cu o cerere la 6 secunde, rulezi comanda de mai jos. Ordinea din fișierul brut se poate schimba la o nouă descărcare, așa că potrivești traducerile după textul englezesc (`en`), nu după `opentdb_index`.
```powershell
python -I scripts/fetch_opentdb.py raw/opentdb
```
