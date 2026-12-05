package com.example.myapplication;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;

import com.example.myapplication.data.repository.AuthRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Clasa Application a aplicației (declarată în AndroidManifest.xml prin android:name).
 *
 * <p>Creează o singură dată dependențele folosite în toată aplicația (repository-urile, iar mai
 * târziu baza de date Room), ca toate ecranele și ViewModel-urile să folosească aceleași
 * instanțe.</p>
 */
public class MovieTriviaApp extends Application {

    private AuthRepository authRepository;

    /** Instanța aplicației, pornind de la orice Context (Activity, ViewModel etc.). */
    @NonNull
    public static MovieTriviaApp from(@NonNull Context context) {
        return (MovieTriviaApp) context.getApplicationContext();
    }

    @NonNull
    public synchronized AuthRepository getAuthRepository() {
        if (authRepository == null) {
            authRepository = new AuthRepository(FirebaseAuth.getInstance(),
                    FirebaseFirestore.getInstance());
        }
        return authRepository;
    }
}
