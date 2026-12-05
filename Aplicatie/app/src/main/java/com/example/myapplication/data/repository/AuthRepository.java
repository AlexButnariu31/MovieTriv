package com.example.myapplication.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.model.UserProfile;
import com.example.myapplication.util.Validators;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Autentificarea cu Firebase Authentication (email + parolă) și profilul public din Firestore
 * ({@code users/{uid}}).
 *
 * <p>Toate operațiile sunt asincrone: rezultatul vine prin {@link Callback}, pe firul principal.
 * Erorile Firebase sunt transformate în mesaje în română din strings.xml.</p>
 */
public class AuthRepository {

    private static final String TAG = "AuthRepository";

    /** Rezultatul unei operații: succes sau ID-ul mesajului de eroare. */
    public interface Callback {
        void onSuccess();

        void onError(@StringRes int message);
    }

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public AuthRepository(@NonNull FirebaseAuth auth, @NonNull FirebaseFirestore db) {
        this.auth = auth;
        this.db = db;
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

    public void signIn(@NonNull String email, @NonNull String password, @NonNull Callback callback) {
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> ensureUserProfile(result.getUser(), callback))
                .addOnFailureListener(e -> fail("signIn", e, callback));
    }

    /**
     * Creează contul, salvează numele afișat în Firebase Auth și creează documentul
     * {@code users/{uid}} (taskul 14). După creare, utilizatorul este deja autentificat.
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
                    UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build();
                    user.updateProfile(request)
                            .onSuccessTask(unused -> userDocument(user.getUid())
                                    .set(UserProfile.newUser(name)))
                            .addOnSuccessListener(unused -> callback.onSuccess())
                            .addOnFailureListener(e -> {
                                // contul există, dar profilul lipsește: la autentificare
                                // ensureUserProfile() îl creează, așa că deconectăm utilizatorul
                                Log.w(TAG, "register: profilul nu a putut fi salvat", e);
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

    public void signOut() {
        auth.signOut();
    }

    /**
     * Verifică la autentificare că există documentul {@code users/{uid}} și îl creează dacă
     * lipsește (de exemplu, dacă salvarea lui a eșuat la înregistrare).
     */
    private void ensureUserProfile(@Nullable FirebaseUser user, @NonNull Callback callback) {
        if (user == null) {
            callback.onError(R.string.auth_error_generic);
            return;
        }
        DocumentReference document = userDocument(user.getUid());
        document.get()
                .onSuccessTask(snapshot -> snapshot.exists()
                        ? Tasks.<Void>forResult(null)
                        : document.set(UserProfile.newUser(
                                Validators.defaultDisplayName(user.getDisplayName(), user.getEmail()))))
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.w(TAG, "ensureUserProfile: profilul nu a putut fi verificat", e);
                    auth.signOut();
                    callback.onError(e instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) e).getCode()
                            == FirebaseFirestoreException.Code.UNAVAILABLE
                            ? R.string.auth_error_network
                            : R.string.auth_error_profile_load);
                });
    }

    @NonNull
    private DocumentReference userDocument(@NonNull String uid) {
        return db.collection(UserProfile.COLLECTION).document(uid);
    }

    private static void fail(@NonNull String operation, @NonNull Exception e,
                             @NonNull Callback callback) {
        Log.w(TAG, operation + " a eșuat", e);
        callback.onError(messageFor(e));
    }

    /** Transformă o excepție Firebase într-un mesaj pentru utilizator. */
    @StringRes
    static int messageFor(@NonNull Exception e) {
        if (e instanceof FirebaseNetworkException) {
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
}
