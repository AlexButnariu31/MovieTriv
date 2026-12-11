package com.example.myapplication.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.MediatorLiveData;

import com.example.myapplication.model.PlayerStats;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Statisticile jucătorului ({@link PlayerStats}), adunate din trei surse: profilul public din
 * Firestore (scorul total și partidele), numărul de quiz-uri și istoricul local din Room
 * (quiz-urile terminate și media pe întrebare).
 *
 * <p>Profilul este ascultat doar cât timp LiveData-ul are observatori activi (ecranul este
 * vizibil), deci ascultarea Firestore se oprește singură când ecranul trece în fundal. Fără
 * internet, Firestore trimite valorile din memoria locală.</p>
 */
public class PlayerStatsLiveData extends MediatorLiveData<PlayerStats> {

    private static final String TAG = "PlayerStatsLiveData";

    private final AuthRepository authRepository;
    @NonNull
    private final String uid;
    @Nullable
    private ListenerRegistration profileRegistration;

    public PlayerStatsLiveData(@NonNull AuthRepository authRepository,
                               @NonNull ScoreRepository scoreRepository,
                               @NonNull QuizRepository quizRepository, @NonNull String uid) {
        super(PlayerStats.EMPTY);
        this.authRepository = authRepository;
        this.uid = uid;
        addSource(quizRepository.observeQuizCount(), count ->
                setValue(current().withTotalQuizzes(count == null ? PlayerStats.UNKNOWN : count)));
        if (!uid.isEmpty()) {
            addSource(scoreRepository.observePlayedQuizCount(uid), count ->
                    setValue(current().withQuizzesPlayed(count == null ? 0 : count)));
            addSource(scoreRepository.observeAveragePerQuestion(uid), average ->
                    setValue(current().withAverage(average)));
        }
    }

    @NonNull
    private PlayerStats current() {
        PlayerStats value = getValue();
        return value == null ? PlayerStats.EMPTY : value;
    }

    @Override
    protected void onActive() {
        super.onActive();
        if (uid.isEmpty() || profileRegistration != null) {
            return;
        }
        profileRegistration = authRepository.observeProfile(uid, new AuthRepository.ProfileListener() {
            @Override
            public void onProfile(@Nullable UserProfile profile) {
                setValue(current().withProfile(profile));
            }

            @Override
            public void onError(@NonNull Exception error) {
                // ultimele valori rămân afișate; fără ele, cardul arată „—”
                Log.w(TAG, "Profilul nu a putut fi încărcat", error);
            }
        });
    }

    @Override
    protected void onInactive() {
        super.onInactive();
        if (profileRegistration != null) {
            profileRegistration.remove();
            profileRegistration = null;
        }
    }
}
