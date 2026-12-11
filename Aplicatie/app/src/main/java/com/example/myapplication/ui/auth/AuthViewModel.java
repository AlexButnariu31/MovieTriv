package com.example.myapplication.ui.auth;

import android.app.Activity;
import android.app.Application;
import android.os.CancellationSignal;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.repository.AuthRepository;
import com.example.myapplication.util.Event;
import com.example.myapplication.util.GoogleSignIn;

/**
 * Starea ecranelor de autentificare și înregistrare. Supraviețuiește rotirii ecranului, deci o
 * cerere în curs nu se pierde și nu se trimite de două ori.
 */
public class AuthViewModel extends AndroidViewModel {

    private final AuthRepository repository;
    private final GoogleSignIn googleSignIn;
    /** Închide fereastra Google dacă ecranul dispare definitiv. */
    private final CancellationSignal googleCancellation = new CancellationSignal();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    /** Mesaj de afișat o singură dată (eroare sau confirmare), ca ID din strings.xml. */
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    /** Se emite când utilizatorul este autentificat și trebuie deschis ecranul principal. */
    private final MutableLiveData<Event<Boolean>> signedIn = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        repository = app.getAuthRepository();
        googleSignIn = app.getGoogleSignIn();
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Event<Integer>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getSignedIn() {
        return signedIn;
    }

    public boolean isAlreadySignedIn() {
        return repository.isSignedIn();
    }

    /**
     * La pornirea cu sesiune păstrată: verifică profilul din Firestore în fundal. Continuă și
     * după ce ecranul se închide, pentru că depozitul trăiește cât aplicația.
     */
    public void checkProfileInBackground() {
        repository.ensureCurrentUserProfile();
    }

    public void signIn(@NonNull String email, @NonNull String password) {
        if (start()) {
            repository.signIn(email, password, signInCallback());
        }
    }

    public void register(@NonNull String displayName, @NonNull String email, @NonNull String password) {
        if (start()) {
            repository.register(displayName, email, password, signInCallback());
        }
    }

    /**
     * Conectarea cu Google: întâi utilizatorul alege contul, apoi Firebase verifică tokenul.
     * Activity-ul este folosit doar ca să se deschidă fereastra; rezultatul vine aici, deci nu se
     * pierde la rotire.
     */
    public void signInWithGoogle(@NonNull Activity activity) {
        if (!start()) {
            return;
        }
        googleSignIn.requestIdToken(activity, googleCancellation, new GoogleSignIn.Callback() {
            @Override
            public void onToken(@NonNull String idToken) {
                repository.signInWithGoogle(idToken, signInCallback());
            }

            @Override
            public void onCancelled() {
                loading.setValue(false);
            }

            @Override
            public void onError(int errorMessage) {
                finishWithError(errorMessage);
            }
        });
    }

    @Override
    protected void onCleared() {
        googleCancellation.cancel();
    }

    public void sendPasswordReset(@NonNull String email) {
        if (start()) {
            repository.sendPasswordReset(email, new AuthRepository.Callback() {
                @Override
                public void onSuccess() {
                    loading.setValue(false);
                    message.setValue(new Event<>(R.string.reset_email_sent));
                }

                @Override
                public void onError(int errorMessage) {
                    finishWithError(errorMessage);
                }
            });
        }
    }

    /** Pornește o operație; întoarce false dacă alta este deja în curs (dublu click). */
    private boolean start() {
        if (Boolean.TRUE.equals(loading.getValue())) {
            return false;
        }
        loading.setValue(true);
        return true;
    }

    private AuthRepository.Callback signInCallback() {
        return new AuthRepository.Callback() {
            @Override
            public void onSuccess() {
                loading.setValue(false);
                signedIn.setValue(new Event<>(true));
            }

            @Override
            public void onError(int errorMessage) {
                finishWithError(errorMessage);
            }
        };
    }

    private void finishWithError(int errorMessage) {
        loading.setValue(false);
        message.setValue(new Event<>(errorMessage));
    }
}
