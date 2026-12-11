# Movie Trivia

Aplicație Android de tip quiz despre filme, scrisă în Java. Jocul are 103 quiz-uri fixe, fiecare cu un titlu și 10 întrebări cu 4 variante de răspuns, mereu în aceeași ordine. Quiz-urile sunt grupate în 11 categorii: 6 genuri (Acțiune, Aventură, Comedie, Dramă, Horror, SF) și 5 colecții (General, Actori, Oscar, Disney, Decenii); un quiz poate face parte din 1–3 categorii. Scorurile se salvează local (Room) și în clasamentul online (Firebase).

## Tehnologii

- Java 11, Android Studio, Gradle cu Kotlin DSL; minSdk 29, targetSdk 37
- Layout-uri XML cu ViewBinding și Material Components 3 (temă proprie, luminoasă și întunecată, cu fontul Nunito, iconițe Material și emoji-uri pentru categorii)
- MVVM: ViewModel, LiveData, repository-uri
- Room pentru quiz-uri, întrebări și istoricul partidelor; Gson pentru citirea `assets/quizzes.json`
- SharedPreferences (ecranul de Setări, cu PreferenceFragmentCompat) și WorkManager pentru notificarea zilnică
- Firebase Authentication (email și parolă sau cont Google, prin Credential Manager) și Cloud Firestore (profil și clasament)

## Ecrane

- **Autentificare** și **Cont nou**, cu validare la tastare și resetarea parolei; butonul „Continuă cu Google” conectează direct cu un cont Google
- **Ecranul principal**: cardul „Statistici” (scorul total, partidele, quiz-urile terminate din total și media pe întrebare), apoi grila de categorii, împărțită în „Genuri” și „Colecții”; fiecare categorie are un emoji și o culoare și arată câte quiz-uri are și câte ai jucat. În bara de sus, cercul cu inițiala jucătorului duce la Profil, iar lupa deschide căutarea
- **Căutarea**: caută quiz-uri după titlu și după numele categoriilor, fără să conteze diacriticele sau literele mari („actiune” găsește „Acțiune”), cu filtru pe categorie (chip-uri); se deschide de pe ecranul principal sau din lista unei categorii, deja filtrată pe ea
- **Lista de quiz-uri** a unei categorii: în antet emoji-ul, descrierea și câte quiz-uri ai jucat; pentru fiecare quiz titlul, descrierea, dificultatea și recordul personal; meniul contextual (long click) are Detalii, Joacă, Clasamentul quiz-ului și Resetează istoricul local
- **Pornirea unui quiz** (BottomSheet): descrierea, categoriile, „10 întrebări · Mediu”, timpul pe întrebare și recordul personal
- **Jocul**: cele 10 întrebări ale quiz-ului, mereu în aceeași ordine (se amestecă doar variantele), într-un card mare, cu temporizator circular după dificultate și scor cu bonus de timp. Scuturarea telefonului (accelerometrul) sare peste întrebare, o singură dată pe joc: 0 puncte, dar nu se numără ca greșită
- **Rezultatul**: scorul într-un cerc care arată procentul de răspunsuri corecte, insigna aurie „Record nou!” și butoanele „Joacă din nou”, „Vezi clasamentul”, „Alte quiz-uri”, „Meniu principal”
- **Statisticile** (fostul ecran Clasament): sus „Statisticile mele”, dedesubt clasamentul, pe două tab-uri: **Global** (scorul total = suma recordurilor din toate quiz-urile) și **Pe quiz** (cel mai bun punctaj mediu pe întrebare, cu quiz-ul ales dintr-o listă derulantă; până la alegere apar cele mai populare trei quiz-uri, cu cel mai bun scor și numele celui care l-a obținut). Are swipe-to-refresh și date offline; un record făcut fără internet este trimis automat când revine conexiunea
- **Profilul**: numele afișat (care se poate schimba), scorul total, numărul de partide și ultimele 10 partide, fiecare cu titlul quiz-ului
- **Setările**: dificultatea, sunetul, tema și notificarea zilnică de la ora 18:00

## Structura depozitului

- `Aplicatie/` – proiectul Android Studio
- `intrebari/` – sursele întrebărilor (originale și Open Trivia Database), planul quiz-urilor și scripturile care generează `quizzes.json`
- `TesteFunctionare/` – testele de funcționare făcute pe emulator (T1, T2, …), cu capturi de ecran

## Rulare

1. Deschide folderul `Aplicatie` în Android Studio.
2. Pune fișierul `google-services.json` din proiectul tău Firebase în `Aplicatie/app/` (nu este inclus în depozit).
3. În Firebase Console activează **Authentication → Email/Password** și **Google**, creează baza **Firestore** și publică regulile din `Aplicatie/firestore.rules`.
4. Creează indexul compus pentru clasamentul unui quiz, descris în `Aplicatie/firestore.indexes.json`: colecția `bestScores`, câmpurile `quizId` (crescător), `average` (descrescător) și `questionCount` (descrescător). Poți folosi și linkul pe care Firestore îl scrie în Logcat la prima deschidere a clasamentului unui quiz (eroarea `FAILED_PRECONDITION`).
5. Pentru conectarea cu Google, adaugă în Firebase Console, la **Project settings → Your apps**, amprenta SHA-1 a fiecărui calculator pe care se compilează aplicația (o afișează `./gradlew signingReport`, la varianta `debug`), apoi descarcă din nou `google-services.json`. Dacă Google nu este activat, fișierul nu conține ID-ul clientului web, iar aplicația nu se compilează (lipsește `default_web_client_id`).
6. Rulează aplicația pe un emulator sau pe un telefon cu Android 10 sau mai nou.

La prima pornire, quiz-urile se încarcă din `Aplicatie/app/src/main/assets/quizzes.json` în baza de date locală. Când modifici fișierul, crește câmpul `"version"`: altfel aplicația păstrează quiz-urile deja încărcate.

### Conectarea cu Google

La prima conectare, Firebase creează singur contul, iar numele contului Google (scurtat la 20 de caractere, dacă e nevoie) devine numele din clasament; se poate schimba din Profil. Dacă adresa are deja un cont cu parolă al cărui email nu a fost confirmat, Firebase păstrează contul și scorurile, dar parola veche nu mai merge: de atunci se intră cu Google sau se resetează parola.

### Trecerea de la categoriile vechi la quiz-uri

Versiunea cu quiz-uri fixe schimbă baza locală (Room, versiunea 2) și datele din Firestore:

- La actualizarea aplicației, baza locală se recreează: istoricul partidelor jucate înainte pe telefon se șterge.
- Recordurile din `bestScores` sunt acum pe quiz (`bestScores/{uid}_{quizId}`, cu câmpul `quizId`), iar scorul total din `users/{uid}` este suma recordurilor: crește doar cu diferența adusă de un record nou.
- Înainte de prima rulare a acestei versiuni, în Firebase Console: publică din nou regulile din `Aplicatie/firestore.rules`, creează indexul de mai sus (cel vechi, pe `categoryId`, se poate șterge), șterge documentele vechi din `bestScores` și pune `totalScore` și `gamesPlayed` pe 0 în fiecare document din `users`.

## Sursa întrebărilor și licențe

Banca de întrebări are 1078 de întrebări în română, dintre care 1030 sunt folosite în cele 103 quiz-uri (detalii în `intrebari/README.md`):

- **858 de întrebări originale**, scrise pentru această aplicație (`"source": "original"`): întrebări pe gen, filme recunoscute după descriere sau după distribuție, replici de completat și întrebări generale;
- **220 de întrebări din [Open Trivia Database](https://opentdb.com)** (`"source": "opentdb"`), din categoria *Entertainment: Film*. Au fost traduse în română și adaptate.

Întrebările din Open Trivia Database sunt folosite sub licența [Creative Commons Attribution-ShareAlike 4.0 (CC BY-SA 4.0)](https://creativecommons.org/licenses/by-sa/4.0/). Versiunile traduse și adaptate rămân sub aceeași licență. Atribuirea apare și în aplicație, în fereastra **Despre** din meniu.

## Aspect: font, iconițe și culori

- **Fontul Nunito** (Google Fonts, licența [SIL Open Font License 1.1](https://openfontlicense.org)) este un *font descărcabil*: nu e inclus în aplicație, ci îl aduce Google Play Services pe telefon (`res/font/`, `res/values/font_certs.xml`, `preloaded_fonts` în manifest). Până se descarcă, sau pe un telefon fără Play Services, textul folosește fontul sistemului.
- **Emoji-urile** categoriilor sunt text simplu, desenat de fontul de emoji al telefonului (`Category.java`), pe un cerc în culoarea categoriei.
- **Iconițele** (de exemplu, lupa și statisticile) sunt din [Material Icons](https://fonts.google.com/icons) (licența Apache 2.0), ca vector drawables în `res/drawable/`.
- **Culorile** sunt în `res/values/colors.xml` (tema luminoasă) și `res/values-night/colors.xml` (tema întunecată): culoarea principală, fundalul cu gradient (`bg_app.xml`) și câte o culoare pentru fiecare categorie. Tema și stilurile (carduri cu colțuri de 24dp, butoane de 52dp, butoanele de răspuns cu colțuri de 16dp) sunt în `themes.xml` și `styles.xml`.
