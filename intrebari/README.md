# Baza de întrebări – Movie Trivia

Toate întrebările au **4 variante de răspuns**, dintre care una singură e corectă.
Fișierul final pentru aplicație este [`questions.json`](questions.json). Se copiază în `app/src/main/assets/`.

## Surse

| Sursă | Rol | Întrebări | Licență |
|---|---|---|---|
| Întrebări originale (`surse/original_*.json`) | bază principală | 270 | scrise pentru proiect, fără restricții |
| Open Trivia Database (`surse/opentdb_ro.json`) | supliment | 121 | CC BY-SA 4.0, traduse și adaptate |

**Întrebările originale** sunt scrise special pentru acest proiect, câte un fișier pe gen. Conțin doar fapte cunoscute și verificabile: distribuție, regizori, premii Oscar, replici, locuri și detalii din filme.

**Open Trivia Database** ([opentdb.com](https://opentdb.com)) pune la dispoziție întrebări sub licența
[Creative Commons Attribution-ShareAlike 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
Din categoria *Entertainment: Film* au fost descărcate toate cele 250 de întrebări cu variante (`raw/opentdb/film_multiple.json`). Dintre ele au fost păstrate 121. Au fost excluse:
- duplicatele întrebărilor originale;
- întrebările care dădeau de gol răspunsul altor întrebări;
- filmele de animație sau foarte obscure;
- întrebările cu variante inventate absurd.

Cele păstrate au fost traduse în română și adaptate. Unele variante greșite, ambigue sau cu nume inventate au fost înlocuite, iar unele formulări au fost clarificate.
Fiecare întrebare tradusă păstrează textul original în engleză (câmpul `en`) și poziția din fișierul brut (`opentdb_index`).

Licența CC BY-SA cere două lucruri:
1. **Atribuire în aplicație**. De exemplu, în ecranul de setări sau „Despre”:
   > Unele întrebări provin din Open Trivia Database (opentdb.com) și sunt folosite sub licența CC BY-SA 4.0. Au fost traduse în română și adaptate.
2. **Aceeași licență pentru întrebările adaptate**. Întrebările cu `"source": "opentdb"` rămân sub CC BY-SA 4.0.

Nu se folosesc: **Sporcle** (termenii site-ului interzic copierea conținutului) și **Wikidata** (renunțat la cerere).

## Categorii

Aplicația deduce categoriile din câmpurile fiecărei întrebări:

| Categorie | Regulă | Întrebări |
|---|---|---|
| Acțiune / Comedie / Horror / SF / Dramă | `genre` | 90 / 72 / 78 / 77 / 74 |
| Anii '80 / '90 / 2000 / 2010+ | `year` (1980–1989, 1990–1999, 2000–2009, ≥ 2010) | 89 / 94 / 90 / 96 |
| Actori celebri | `actor` nu este `null` | 197 |

Filmele dinainte de 1980 apar doar în categoriile pe gen.
Fiecare categorie are peste 30 de întrebări, deci un quiz de 30 nu repetă nicio întrebare.

Dificultate: 1 (ușor) = 152, 2 (mediu) = 197, 3 (greu) = 42. Pentru OpenTDB: easy = 1, medium = 2, hard = 3.

## Formatul fișierului final

```json
{
 "version": 1,
 "questions": [
  {"text": "Ce actor îl interpretează pe polițistul John McClane în „Die Hard” (1988)?",
   "options": ["Mel Gibson", "Bruce Willis", "Sylvester Stallone", "Arnold Schwarzenegger"],
   "correctIndex": 1, "genre": "Acțiune", "year": 1988, "actor": "Bruce Willis",
   "difficulty": 1, "source": "original"}
 ]
}
```

Poziția răspunsului corect (`correctIndex`) e amestecată determinist, pe baza textului întrebării.
Așa, rularea repetată dă același fișier, iar o întrebare nouă nu le schimbă pe celelalte.

## Structura folderului

```
intrebari/
├── questions.json            ← fișierul pentru aplicație (generat)
├── surse/
│   ├── original_actiune.json   original_comedie.json   original_horror.json
│   ├── original_sf.json        original_drama.json
│   └── opentdb_ro.json       ← traducerile OpenTDB, cu textul original
├── raw/opentdb/film_multiple.json   ← descărcarea brută OpenTDB (engleză)
└── scripts/
    ├── fetch_opentdb.py      ← descarcă întrebările OpenTDB
    └── merge_questions.py    ← validează, combină și scrie questions.json
```

## Cum adaugi întrebări și regenerezi fișierul

1. Adaugi o linie într-un fișier `surse/original_*.json`:
   ```json
   {"text": "...?", "correct": "...", "wrong": ["...", "...", "..."], "genre": "Horror", "year": 1999, "actor": null, "difficulty": 2}
   ```
   `genre` este unul dintre: `Acțiune`, `Comedie`, `Horror`, `SF`, `Dramă`.
2. Rulezi din folderul `intrebari`:
   ```powershell
   python -I scripts/merge_questions.py surse questions.json
   ```
   Scriptul oprește generarea dacă găsește o problemă: o variantă lipsă, variante duplicate, un gen necunoscut, o întrebare repetată sau o categorie cu mai puțin de 30 de întrebări.

Pentru a descărca din nou întrebările OpenTDB, cu o cerere la 6 secunde, rulezi comanda de mai jos. Ordinea din fișierul brut se poate schimba la o nouă descărcare, așa că potrivești traducerile după textul englezesc (`en`), nu după `opentdb_index`.
```powershell
python -I scripts/fetch_opentdb.py raw/opentdb
```
