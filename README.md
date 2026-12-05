# Movie Trivia

Aplicație Android de tip quiz despre filme, scrisă în Java. Întrebările au 4 variante de răspuns și sunt grupate în 10 categorii: 5 genuri, 4 decenii și „Actori celebri”. Un joc are între 10 și 30 de întrebări. Scorurile se salvează local (Room) și în clasamentul online (Firebase).

## Tehnologii

- Java 11, Android Studio, Gradle cu Kotlin DSL; minSdk 29, targetSdk 37
- Layout-uri XML cu ViewBinding și Material Components 3
- MVVM: ViewModel, LiveData, repository-uri
- Room pentru întrebări și istoricul partidelor; Gson pentru citirea `assets/questions.json`
- Firebase Authentication (email și parolă) și Cloud Firestore (profil și clasament)

## Structura depozitului

- `Aplicatie/` – proiectul Android Studio
- `intrebari/` – sursele întrebărilor (originale și Open Trivia Database) și scripturile care generează `questions.json`

## Rulare

1. Deschide folderul `Aplicatie` în Android Studio.
2. Pune fișierul `google-services.json` din proiectul tău Firebase în `Aplicatie/app/` (nu este inclus în depozit).
3. În Firebase Console activează **Authentication → Email/Password**, creează baza **Firestore** și publică regulile din `Aplicatie/firestore.rules`.
4. Rulează aplicația pe un emulator sau pe un telefon cu Android 10 sau mai nou.

La prima pornire, întrebările se încarcă din `Aplicatie/app/src/main/assets/questions.json` în baza de date locală. Când modifici fișierul, crește câmpul `"version"`: altfel aplicația păstrează întrebările deja încărcate.

## Sursa întrebărilor și licențe

Fișierul `questions.json` are 391 de întrebări în română (detalii în `intrebari/README.md`):

- **270 de întrebări originale**, scrise pentru această aplicație (`"source": "original"`);
- **121 de întrebări din [Open Trivia Database](https://opentdb.com)** (`"source": "opentdb"`), din categoria *Entertainment: Film*. Au fost traduse în română și adaptate.

Întrebările din Open Trivia Database sunt folosite sub licența [Creative Commons Attribution-ShareAlike 4.0 (CC BY-SA 4.0)](https://creativecommons.org/licenses/by-sa/4.0/). Versiunile traduse și adaptate rămân sub aceeași licență. Atribuirea apare și în aplicație, în fereastra **Despre** din meniu.
