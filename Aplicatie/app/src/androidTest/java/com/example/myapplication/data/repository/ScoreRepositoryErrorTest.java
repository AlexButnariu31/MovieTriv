package com.example.myapplication.data.repository;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.firebase.firestore.FirebaseFirestoreException;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Deosebirea dintre lipsa internetului și un refuz al serverului. Rulează pe emulator, pentru că
 * erorile Firestore folosesc clase Android.
 */
@RunWith(AndroidJUnit4.class)
public class ScoreRepositoryErrorTest {

    @Test
    public void onlyAnUnreachableServerCountsAsNoInternet() {
        assertTrue(ScoreRepository.isConnectionError(error(
                FirebaseFirestoreException.Code.UNAVAILABLE)));
        assertTrue(ScoreRepository.isConnectionError(error(
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)));
        assertFalse(ScoreRepository.isConnectionError(error(
                FirebaseFirestoreException.Code.PERMISSION_DENIED)));
        assertFalse(ScoreRepository.isConnectionError(new IllegalStateException()));
        assertFalse(ScoreRepository.isConnectionError(null));
    }

    private static FirebaseFirestoreException error(FirebaseFirestoreException.Code code) {
        return new FirebaseFirestoreException("test", code);
    }
}
