# Movie Trivia

Aplicație Android de tip quiz despre filme, scrisă în Java. Întrebările au 4 variante de răspuns și sunt grupate în 10 categorii: 5 genuri, 4 decenii și „Actori celebri”. Un joc are între 10 și 30 de întrebări. Scorurile se salvează local (Room) și în clasamentul online (Firebase).

## Tehnologii

- Java 11, Android Studio, Gradle cu Kotlin DSL; minSdk 29, targetSdk 37
- Layout-uri XML cu ViewBinding și Material Components 3
- MVVM: ViewModel, LiveData, repository-uri
- Room pentru întrebări și istoricul partidelor; Gson pentru citirea `assets/questions.json`
- SharedPreferences (ecranul de Setări, cu PreferenceFragmentCompat) și WorkManager pentru notificarea zilnică
- Firebase Authentication (email și parolă) și Cloud Firestore (profil și clasament)

## Ecrane

- **Autentificare** și **Cont nou**, cu validare la tastare și resetarea parolei
- **Ecranul principal**: grila de categorii cu filtru, meniul contextual al unei categorii și meniul de opțiuni
- **Jocul**: 10–30 de întrebări, temporizator după dificultate, scor cu bonus de timp
- **Rezultatul**: scorul, mesajul „Record nou!” și butoanele „Joacă din nou”, „Vezi clasamentul”, „Meniu principal”
- **Clasamentul**: global (scorul total) sau pe categorie (cel mai bun punctaj mediu pe întrebare), cu swipe-to-refresh și date offline. Un record făcut fără internet este trimis automat când revine conexiunea
- **Profilul**: numele afișat (care se poate schimba), scorul total, numărul de partide și ultimele 10 partide
- **Setările**: dificultatea, sunetul, tema și notificarea zilnică de la ora 18:00

## Structura depozitului

- `Aplicatie/` – proiectul Android Studio
- `intrebari/` – sursele întrebărilor (originale și Open Trivia Database) și scripturile care generează `questions.json`
- `TesteFunctionare/` – testele de funcționare făcute pe emulator (T1, T2, …), cu capturi de ecran

## Rulare

1. Deschide folderul `Aplicatie` în Android Studio.
2. Pune fișierul `google-services.json` din proiectul tău Firebase în `Aplicatie/app/` (nu este inclus în depozit).
3. În Firebase Console activează **Authentication → Email/Password**, creează baza **Firestore** și publică regulile din `Aplicatie/firestore.rules`.
4. Creează indexul compus pentru clasamentul pe categorie, descris în `Aplicatie/firestore.indexes.json`: colecția `bestScores`, câmpurile `categoryId` (crescător), `average` (descrescător) și `questionCount` (descrescător). Poți folosi și linkul pe care Firestore îl scrie în Logcat la prima deschidere a unui clasament pe categorie (eroarea `FAILED_PRECONDITION`).
5. Rulează aplicația pe un emulator sau pe un telefon cu Android 10 sau mai nou.

La prima pornire, întrebările se încarcă din `Aplicatie/app/src/main/assets/questions.json` în baza de date locală. Când modifici fișierul, crește câmpul `"version"`: altfel aplicația păstrează întrebările deja încărcate.

## Sursa întrebărilor și licențe

Fișierul `questions.json` are 391 de întrebări în română (detalii în `intrebari/README.md`):

- **270 de întrebări originale**, scrise pentru această aplicație (`"source": "original"`);
- **121 de întrebări din [Open Trivia Database](https://opentdb.com)** (`"source": "opentdb"`), din categoria *Entertainment: Film*. Au fost traduse în română și adaptate.

Întrebările din Open Trivia Database sunt folosite sub licența [Creative Commons Attribution-ShareAlike 4.0 (CC BY-SA 4.0)](https://creativecommons.org/licenses/by-sa/4.0/). Versiunile traduse și adaptate rămân sub aceeași licență. Atribuirea apare și în aplicație, în fereastra **Despre** din meniu.
