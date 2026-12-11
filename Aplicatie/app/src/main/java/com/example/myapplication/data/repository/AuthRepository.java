package com.example.myapplication.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;
import com.example.myapplication.util.GoogleSignIn;
import com.example.myapplication.util.Validators;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Autentificarea cu Firebase Authentication (email + parolă sau cont Google) și profilul public
 * din Firestore
 * ({@code users/{uid}}).
 *
 * <p>Toate operațiile sunt asincrone: rezultatul vine prin {@link Callback}, pe firul principal.
 * Erorile Firebase sunt transformate în mesaje în română din strings.xml.</p>
 *
 * <p>Fără conexiune, Firestore nu raportează o eroare la scriere: păstrează scrierea într-o coadă
 * locală (salvată pe disc) și o trimite singur când revine rețeaua. De aceea salvarea profilului
 * așteaptă confirmarea serverului cel mult {@link #NETWORK_TIMEOUT_SECONDS} secunde, iar apoi
 * aplicația merge mai departe.</p>
 */
public class AuthRepository {

    private static final String TAG = "AuthRepository";

    /** Cât așteptăm un răspuns de la server înainte să mergem mai departe fără el. */
    static final long NETWORK_TIMEOUT_SECONDS = 10;

    /** Rezultatul unei operații: succes sau ID-ul mesajului de eroare. */
    public interface Callback {
        void onSuccess();

        void onError(@StringRes int message);
    }

    /** Profilul din Firestore, primit la fiecare modificare a documentului. */
    public interface ProfileListener {
        /** {@code profile} este {@code null} dacă documentul nu există (încă). */
        void onProfile(@Nullable UserProfile profile);

        void onError(@NonNull Exception error);
    }

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final GoogleSignIn googleSignIn;

    public AuthRepository(@NonNull FirebaseAuth auth, @NonNull FirebaseFirestore db,
                          @NonNull GoogleSignIn googleSignIn) {
        this.auth = auth;
        this.db = db;
        this.googleSignIn = googleSignIn;
        // emailurile trimise de Firebase (de exemplu, resetarea parolei) vor fi în română
        auth.setLanguageCode("ro");
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    /** Firebase păstrează sesiunea între porniri, deci utilizatorul rămâne logat. */
    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    /**
     * Autentificarea. După ea se verifică profilul din Firestore și se creează dacă lipsește.
     * Dacă Firestore nu poate fi contactat, utilizatorul intră totuși, iar profilul se verifică
     * din nou la următoarea pornire ({@link #ensureCurrentUserProfile()}).
     */
    public void signIn(@NonNull String email, @NonNull String password, @NonNull Callback callback) {
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> onSignedIn(result, callback))
                .addOnFailureListener(e -> fail("signIn", e, callback));
    }

    /**
     * Autentificarea cu un cont Google (taskul 44), cu tokenul primit de la {@link GoogleSignIn}.
     * La prima conectare Firebase creează singur contul, iar profilul public primește numele
     * contului Google, adaptat la regulile numelui afișat.
     */
    public void signInWithGoogle(@NonNull String idToken, @NonNull Callback callback) {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnSuccessListener(result -> onSignedIn(result, callback))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "signInWithGoogle a eșuat", e);
                    callback.onError(googleMessageFor(e));
                });
    }

    /** Pasul comun celor două autentificări: profilul din Firestore trebuie să existe. */
    private void onSignedIn(@NonNull AuthResult result, @NonNull Callback callback) {
        FirebaseUser user = result.getUser();
        if (user == null) {
            callback.onError(R.string.auth_error_generic);
            return;
        }
        ensureUserProfile(user)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    if (isOffline(e)) {
                        Log.w(TAG, "signIn: Firestore indisponibil, profilul se verifică la următoarea pornire", e);
                        callback.onSuccess();
                        return;
                    }
                    // de exemplu, regulile Firestore resping cererea
                    Log.w(TAG, "signIn: profilul nu a putut fi verificat", e);
                    signOut();
                    callback.onError(R.string.auth_error_profile_load);
                });
    }

    /**
     * Creează contul și documentul {@code users/{uid}} (taskul 14). După creare, utilizatorul
     * este deja autentificat.
     *
     * <p>Numele afișat se salvează și în Firebase Auth (pentru salut și ca rezervă dacă
     * documentul trebuie recreat). Cele două salvări pornesc în paralel; doar eșecul profilului
     * din Firestore oprește înregistrarea.</p>
     */
    public void register(@NonNull String displayName, @NonNull String email, @NonNull String password,
                         @NonNull Callback callback) {
        String name = displayName.trim();
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError(R.string.auth_error_generic);
                        return;
                    }
                    Task<Void> profile = saveProfile(user.getUid(), name);
                    Task<Void> authName = withTimeout(user.updateProfile(
                            new UserProfileChangeRequest.Builder().setDisplayName(name).build()))
                            .continueWith(task -> {
                                if (!task.isSuccessful()) {
                                    Log.w(TAG, "register: numele nu a fost salvat în Firebase Auth",
                                            task.getException());
                                }
                                return null;
                            });

                    Tasks.whenAllComplete(profile, authName).addOnCompleteListener(done -> {
                        if (profile.isSuccessful()) {
                            callback.onSuccess();
                            return;
                        }
                        // contul există, dar profilul a fost respins: la autentificare,
                        // ensureUserProfile() încearcă din nou, așa că deconectăm utilizatorul
                        Log.w(TAG, "register: profilul nu a putut fi salvat", profile.getException());
                        auth.signOut();
                        callback.onError(R.string.auth_error_profile);
                    });
                })
                .addOnFailureListener(e -> fail("register", e, callback));
    }

    /**
     * Trimite emailul de resetare. Firebase nu spune dacă adresa are cont (protecție împotriva
     * aflării adreselor înregistrate), de aceea mesajul de succes este formulat condiționat.
     */
    public void sendPasswordReset(@NonNull String email, @NonNull Callback callback) {
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> fail("sendPasswordReset", e, callback));
    }

    /** Deconectarea completă: din Firebase și, dacă a fost folosit, din contul Google ales. */
    public void signOut() {
        auth.signOut();
        googleSignIn.forgetAccount();
    }

    /**
     * Urmărește documentul {@code users/{uid}} (profilul: scorul total și numărul de partide).
     * Fără internet, Firestore trimite datele din memoria locală, inclusiv scrierile care
     * așteaptă în coadă. Ascultarea se oprește cu {@link ListenerRegistration#remove()}.
     */
    @NonNull
    public ListenerRegistration observeProfile(@NonNull String uid, @NonNull ProfileListener listener) {
        return userDocument(uid).addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                listener.onError(error);
            } else if (snapshot != null) {
                listener.onProfile(snapshot.exists() ? snapshot.toObject(UserProfile.class) : null);
            }
        });
    }

    /**
     * Schimbă numele afișat (taskul 41) peste tot unde apare: în {@code users/{uid}} și în
     * toate recordurile utilizatorului din {@code bestScores}, într-un singur batch, ca numele
     * să fie același în ambele clasamente, apoi în Firebase Auth (pentru salut).
     *
     * <p>Recordurile se citesc direct de pe server: din memoria locală ar putea lipsi unele, iar
     * clasamentul ar rămâne cu numele vechi. Fără internet, operația se oprește cu mesajul de
     * eroare de rețea.</p>
     */
    public void updateDisplayName(@NonNull String newName, @NonNull Callback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError(R.string.auth_error_generic);
            return;
        }
        String name = newName.trim();
        String uid = user.getUid();
        db.collection(LeaderboardEntry.COLLECTION).whereEqualTo("uid", uid).get(Source.SERVER)
                .onSuccessTask(records -> {
                    WriteBatch batch = db.batch();
                    batch.update(userDocument(uid), "displayName", name);
                    for (DocumentSnapshot record : records.getDocuments()) {
                        batch.update(record.getReference(), "displayName", name);
                    }
                    return withTimeout(batch.commit());
                })
                .onSuccessTask(unused -> withTimeout(user.updateProfile(
                        new UserProfileChangeRequest.Builder().setDisplayName(name).build())))
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> fail("updateDisplayName", e, callback));
    }

    /**
     * Pentru pornirea cu sesiune păstrată, când ecranul de autentificare este sărit: verifică
     * profilul în fundal, fără să blocheze utilizatorul, și îl creează dacă lipsește. Pornește
     * totodată Firestore, care trimite eventualele scrieri rămase în coadă de data trecută.
     */
    public void ensureCurrentUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return;
        }
        ensureUserProfile(user).addOnFailureListener(e ->
                Log.w(TAG, "Verificarea profilului la pornire a eșuat; se reîncearcă la următoarea pornire", e));
    }

    /**
     * Verifică dacă există documentul {@code users/{uid}} și îl creează dacă lipsește (de
     * exemplu, dacă salvarea lui a eșuat la înregistrare). Un profil care așteaptă încă în coada
     * locală este văzut ca existent, deci nu se scrie de două ori.
     */
    @NonNull
    private Task<Void> ensureUserProfile(@NonNull FirebaseUser user) {
        return userDocument(user.getUid()).get()
                .onSuccessTask(snapshot -> snapshot.exists()
                        ? Tasks.<Void>forResult(null)
                        : saveProfile(user.getUid(),
                                Validators.defaultDisplayName(user.getDisplayName(), user.getEmail())));
    }

    /**
     * Scrie profilul unui cont nou. Dacă serverul nu confirmă în
     * {@link #NETWORK_TIMEOUT_SECONDS} secunde, considerăm salvarea reușită: scrierea rămâne în
     * coada locală Firestore și ajunge pe server când revine conexiunea. Un refuz al serverului
     * (de exemplu, din regulile de securitate) rămâne eroare.
     */
    @NonNull
    private Task<Void> saveProfile(@NonNull String uid, @NonNull String displayName) {
        return withTimeout(userDocument(uid).set(UserProfile.newUser(displayName)))
                .continueWithTask(task -> {
                    if (task.getException() instanceof TimeoutException) {
                        Log.i(TAG, "Profilul așteaptă conexiunea și va fi trimis automat");
                        return Tasks.forResult(null);
                    }
                    return task;
                });
    }

    @NonNull
    private static <T> Task<T> withTimeout(@NonNull Task<T> task) {
        return Tasks.withTimeout(task, NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    @NonNull
    private DocumentReference userDocument(@NonNull String uid) {
        return db.collection(UserProfile.COLLECTION).document(uid);
    }

    /** Erorile care înseamnă „serverul nu a putut fi contactat”, nu „cererea a fost refuzată”. */
    private static boolean isOffline(@NonNull Exception e) {
        return e instanceof TimeoutException
                || e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.UNAVAILABLE;
    }

    private static void fail(@NonNull String operation, @NonNull Exception e,
                             @NonNull Callback callback) {
        Log.w(TAG, operation + " a eșuat", e);
        callback.onError(messageFor(e));
    }

    /** Transformă o excepție Firebase într-un mesaj pentru utilizator. */
    @StringRes
    static int messageFor(@NonNull Exception e) {
        if (e instanceof FirebaseNetworkException || isOffline(e)) {
            return R.string.auth_error_network;
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return R.string.auth_error_too_many_requests;
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return R.string.auth_error_email_in_use;
        }
        // trebuie verificată înaintea lui FirebaseAuthInvalidCredentialsException (o extinde)
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return R.string.auth_error_weak_password;
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            return "ERROR_USER_DISABLED".equals(((FirebaseAuthInvalidUserException) e).getErrorCode())
                    ? R.string.auth_error_user_disabled
                    : R.string.auth_error_invalid_credentials;
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "ERROR_INVALID_EMAIL".equals(((FirebaseAuthInvalidCredentialsException) e).getErrorCode())
                    ? R.string.error_email_invalid
                    : R.string.auth_error_invalid_credentials;
        }
        return R.string.auth_error_generic;
    }

    /** Ca {@link #messageFor}, dar fără mesajele despre email și parolă. */
    @StringRes
    static int googleMessageFor(@NonNull Exception e) {
        int message = messageFor(e);
        return message == R.string.auth_error_network
                || message == R.string.auth_error_too_many_requests
                || message == R.string.auth_error_user_disabled
                || message == R.string.auth_error_email_in_use
                ? message : R.string.auth_error_google;
    }
}
