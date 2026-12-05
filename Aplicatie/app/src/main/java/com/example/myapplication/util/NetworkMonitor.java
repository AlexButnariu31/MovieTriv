package com.example.myapplication.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;

/**
 * Starea conexiunii la internet, din ConnectivityManager.
 *
 * <p>Firestore păstrează scrierile simple în coadă cât telefonul e offline, dar o tranzacție are
 * nevoie de server și, fără internet, eșuează abia după zeci de secunde. De aceea
 * {@code ScoreRepository} întreabă întâi {@link #isOnline()}, iar recordurile rămase netrimise
 * pleacă din nou prin {@link #whenOnline(Runnable)}.</p>
 */
public class NetworkMonitor {

    private final ConnectivityManager connectivity;

    public NetworkMonitor(@NonNull Context context) {
        connectivity = context.getSystemService(ConnectivityManager.class);
    }

    /** Există o rețea cu acces la internet (Wi-Fi sau date mobile)? */
    public boolean isOnline() {
        Network network = connectivity.getActiveNetwork();
        NetworkCapabilities capabilities = network == null
                ? null
                : connectivity.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    /**
     * Rulează {@code action} de fiecare dată când rețeaua implicită devine funcțională
     * (validată de sistem), inclusiv imediat după înregistrare, dacă există deja internet.
     * Acțiunea rulează pe un fir al sistemului, nu pe cel principal.
     */
    public void whenOnline(@NonNull Runnable action) {
        connectivity.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            private boolean validated;

            @Override
            public void onCapabilitiesChanged(@NonNull Network network,
                                              @NonNull NetworkCapabilities capabilities) {
                boolean nowValidated = capabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                if (nowValidated && !validated) {
                    action.run();
                }
                validated = nowValidated;
            }

            @Override
            public void onLost(@NonNull Network network) {
                validated = false;
            }
        });
    }
}
