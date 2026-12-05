package com.example.myapplication.util;

import androidx.annotation.Nullable;

/**
 * Învelește o valoare transmisă prin LiveData care trebuie tratată o singură dată
 * (un mesaj de eroare, o navigare). Fără ea, la rotirea ecranului LiveData ar retrimite
 * ultima valoare și mesajul ar apărea din nou.
 */
public class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    /** Valoarea, doar la primul apel; după aceea întoarce {@code null}. */
    @Nullable
    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }

    /** Valoarea, chiar dacă evenimentul a fost deja tratat. */
    public T peekContent() {
        return content;
    }
}
