package com.example.myapplication.util;

import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException;
import androidx.credentials.exceptions.GetCredentialUnsupportedException;
import androidx.credentials.exceptions.NoCredentialException;

import com.example.myapplication.R;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import java.util.concurrent.Executor;

/**
 * Alegerea contului Google, prin Credential Manager (taskul 44). Rezultatul este un token de
 * identitate pe care {@code AuthRepository} îl dă mai departe Firebase-ului; parola contului
 * Google nu ajunge niciodată în aplicație.
 *
 * <p>{@code R.string.default_web_client_id} este generat la compilare din google-services.json.
 * Ca Google să accepte cererea, amprenta SHA-1 a cheii cu care e semnată aplicația trebuie
 * adăugată în Firebase Console (vezi README).</p>
 */
public final class GoogleSignIn {

    private static final String TAG = "GoogleSignIn";

    /** Rezultatul alegerii contului; se apelează pe firul principal. */
    public interface Callback {
        void onToken(@NonNull String idToken);

        /** Utilizatorul a închis fereastra fără să aleagă un cont. */
        void onCancelled();

        void onError(@StringRes int message);
    }

    private final CredentialManager credentialManager;
    private final Executor mainExecutor;

    public GoogleSignIn(@NonNull Context context) {
        credentialManager = CredentialManager.create(context.getApplicationContext());
        mainExecutor = ContextCompat.getMainExecutor(context);
    }

    /**
     * Deschide fereastra Google în care utilizatorul alege contul.
     *
     * @param activity ecranul deasupra căruia apare fereastra
     */
    public void requestIdToken(@NonNull Activity activity, @NonNull CancellationSignal cancellation,
                               @NonNull Callback callback) {
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(new GetSignInWithGoogleOption.Builder(
                        activity.getString(R.string.default_web_client_id)).build())
                .build();
        credentialManager.getCredentialAsync(activity, request, cancellation, mainExecutor,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        String idToken = idTokenFrom(response.getCredential());
                        if (idToken == null) {
                            callback.onError(R.string.auth_error_google);
                        } else {
                            callback.onToken(idToken);
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        Log.w(TAG, "Alegerea contului Google s-a oprit", e);
                        if (e instanceof GetCredentialCancellationException) {
                            callback.onCancelled();
                        } else {
                            callback.onError(messageFor(e));
                        }
                    }
                });
    }

    /**
     * La deconectare: uită contul ales, ca la următoarea autentificare utilizatorul să poată
     * alege altul.
     */
    public void forgetAccount() {
        credentialManager.clearCredentialStateAsync(new ClearCredentialStateRequest(), null,
                mainExecutor, new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                        // nimic de făcut: contul a fost uitat
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        // de exemplu, un telefon fără Google Play Services
                        Log.w(TAG, "Contul Google ales nu a putut fi uitat", e);
                    }
                });
    }

    @Nullable
    private static String idTokenFrom(@NonNull Credential credential) {
        if (credential instanceof CustomCredential && isGoogleIdToken(credential.getType())) {
            try {
                return GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
            } catch (RuntimeException e) {
                Log.w(TAG, "Răspunsul de la Google nu a putut fi citit", e);
                return null;
            }
        }
        Log.w(TAG, "Tip de răspuns neașteptat: " + credential.getType());
        return null;
    }

    private static boolean isGoogleIdToken(@NonNull String type) {
        return GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(type)
                || GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL.equals(type);
    }

    @StringRes
    private static int messageFor(@NonNull GetCredentialException e) {
        if (e instanceof NoCredentialException) {
            return R.string.auth_error_google_no_account;
        }
        if (e instanceof GetCredentialProviderConfigurationException
                || e instanceof GetCredentialUnsupportedException) {
            return R.string.auth_error_google_unavailable;
        }
        return R.string.auth_error_google;
    }
}
