package com.example.myapplication.ui.profile;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.data.repository.AuthRepository;
import com.example.myapplication.model.UserProfile;
import com.example.myapplication.util.Event;
import com.example.myapplication.util.Validators;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.List;

/**
 * Datele profilului (taskurile 40–41): profilul public din Firestore (nume, scor total, număr
 * de partide), emailul din FirebaseAuth, ultimele partide din Room și schimbarea numelui.
 *
 * <p>Profilul din Firestore este urmărit cât timp trăiește ViewModel-ul, deci după schimbarea
 * numelui sau după o partidă nouă valorile se actualizează singure.</p>
 */
public class ProfileViewModel extends AndroidViewModel {

    private static final String TAG = "ProfileViewModel";

    private final AuthRepository authRepository;
    private final String email;
    private final String authName;
    private final MutableLiveData<UserProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<Boolean> profileError = new MutableLiveData<>(false);
    private final LiveData<List<GameHistoryDao.GameWithQuiz>> recentGames;
    private final MutableLiveData<Boolean> renaming = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    @Nullable
    private ListenerRegistration profileRegistration;

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        authRepository = app.getAuthRepository();
        FirebaseUser user = authRepository.getCurrentUser();
        String uid = user == null ? "" : user.getUid();
        email = user == null || user.getEmail() == null ? "" : user.getEmail();
        authName = user == null ? Validators.FALLBACK_NAME
                : Validators.defaultDisplayName(user.getDisplayName(), user.getEmail());

        if (uid.isEmpty()) {
            recentGames = new MutableLiveData<>(Collections.emptyList());
            return;
        }
        recentGames = app.getScoreRepository().observeRecentGames(uid);
        profileRegistration = authRepository.observeProfile(uid, new AuthRepository.ProfileListener() {
            @Override
            public void onProfile(@Nullable UserProfile value) {
                profileError.setValue(false);
                profile.setValue(value);
            }

            @Override
            public void onError(@NonNull Exception error) {
                Log.w(TAG, "Profilul nu a putut fi încărcat", error);
                profileError.setValue(true);
            }
        });
    }

    /** Profilul din Firestore; {@code null} cât timp se încarcă sau dacă documentul lipsește. */
    @NonNull
    public LiveData<UserProfile> getProfile() {
        return profile;
    }

    @NonNull
    public LiveData<Boolean> getProfileError() {
        return profileError;
    }

    @NonNull
    public LiveData<List<GameHistoryDao.GameWithQuiz>> getRecentGames() {
        return recentGames;
    }

    /** Schimbarea numelui este în curs (se afișează un indicator de progres). */
    @NonNull
    public LiveData<Boolean> getRenaming() {
        return renaming;
    }

    /** Mesaje de afișat o singură dată (Snackbar), ca ID-uri din strings.xml. */
    @NonNull
    public LiveData<Event<Integer>> getMessage() {
        return message;
    }

    /** Emailul contului, vizibil doar utilizatorului curent (nu se salvează în Firestore). */
    @NonNull
    public String getEmail() {
        return email;
    }

    /** Numele afișat: din Firestore, iar până la încărcare, cel din FirebaseAuth. */
    @NonNull
    public String getDisplayName() {
        UserProfile value = profile.getValue();
        if (value != null && value.getDisplayName() != null && !value.getDisplayName().isEmpty()) {
            return value.getDisplayName();
        }
        return authName;
    }

    /**
     * Validează numele nou și, dacă este corect, îl salvează în Firestore și în FirebaseAuth.
     *
     * @return {@link Validators#VALID} dacă salvarea a pornit (sau numele nu s-a schimbat),
     * altfel ID-ul mesajului de eroare pentru câmpul din dialog
     */
    @StringRes
    public int rename(@Nullable String newName) {
        int error = Validators.validateDisplayName(newName);
        if (error != Validators.VALID || newName == null) {
            return error;
        }
        String name = newName.trim();
        if (name.equals(getDisplayName()) || Boolean.TRUE.equals(renaming.getValue())) {
            return Validators.VALID;
        }
        renaming.setValue(true);
        authRepository.updateDisplayName(name, new AuthRepository.Callback() {
            @Override
            public void onSuccess() {
                renaming.setValue(false);
                message.setValue(new Event<>(R.string.profile_name_changed));
            }

            @Override
            public void onError(int text) {
                renaming.setValue(false);
                message.setValue(new Event<>(text));
            }
        });
        return Validators.VALID;
    }

    @Override
    protected void onCleared() {
        if (profileRegistration != null) {
            profileRegistration.remove();
        }
    }
}
