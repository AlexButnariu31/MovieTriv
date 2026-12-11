package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.R;

import org.junit.Test;

public class ValidatorsTest {

    @Test
    public void validEmailsAreAccepted() {
        assertEquals(Validators.VALID, Validators.validateEmail("ana@example.com"));
        assertEquals(Validators.VALID, Validators.validateEmail("ana.pop+quiz@mail.example.ro"));
        assertEquals(Validators.VALID, Validators.validateEmail("  ana@example.com  "));
    }

    @Test
    public void emptyEmailIsRequired() {
        assertEquals(R.string.error_email_required, Validators.validateEmail(""));
        assertEquals(R.string.error_email_required, Validators.validateEmail("   "));
        assertEquals(R.string.error_email_required, Validators.validateEmail(null));
    }

    @Test
    public void malformedEmailsAreRejected() {
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("ana"));
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("ana@"));
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("ana@example"));
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("ana@@example.com"));
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("ana pop@example.com"));
    }

    @Test
    public void passwordNeedsAtLeastSixCharacters() {
        assertEquals(R.string.error_password_required, Validators.validatePassword(""));
        assertEquals(R.string.error_password_too_short, Validators.validatePassword("12345"));
        assertEquals(Validators.VALID, Validators.validatePassword("123456"));
    }

    @Test
    public void loginPasswordIsOnlyRequired() {
        assertEquals(R.string.error_password_required, Validators.validateLoginPassword(""));
        assertEquals(R.string.error_password_required, Validators.validateLoginPassword(null));
        assertEquals(Validators.VALID, Validators.validateLoginPassword("123"));
    }

    @Test
    public void defaultDisplayNameComesFromAuthOrEmail() {
        assertEquals("Ana Maria", Validators.defaultDisplayName(" Ana Maria ", "ana@example.com"));
        assertEquals("ana.pop", Validators.defaultDisplayName(null, "ana.pop@example.com"));
        // „+” nu este permis în nume, așa că se elimină
        assertEquals("anaquiz", Validators.defaultDisplayName("", "ana+quiz@example.com"));
        assertEquals("abcdefghijklmnopqrst",
                Validators.defaultDisplayName(null, "abcdefghijklmnopqrstuvwxyz@example.com"));
        assertEquals(Validators.FALLBACK_NAME, Validators.defaultDisplayName(null, "al@example.com"));
        assertEquals(Validators.FALLBACK_NAME, Validators.defaultDisplayName(null, null));
    }

    /** Numele unui cont Google poate fi mai lung sau poate conține alte caractere. */
    @Test
    public void googleNameIsAdaptedInsteadOfUsingTheEmail() {
        assertEquals("Maria Alexandra", Validators.defaultDisplayName(
                "Maria Alexandra Constantinescu", "secret@example.com"));
        assertEquals("ADouaPersoanaCuNumeL", Validators.defaultDisplayName(
                "ADouaPersoanaCuNumeLung", "secret@example.com"));
        assertEquals("Ana OBrien", Validators.defaultDisplayName(
                "Ana O'Brien", "secret@example.com"));
        assertEquals("Abcdefghij Klmnopqrs", Validators.defaultDisplayName(
                "Abcdefghij Klmnopqrs Tuv", "secret@example.com"));
        // doar simboluri: rămâne emailul
        assertEquals("ana.pop", Validators.defaultDisplayName("***", "ana.pop@example.com"));
    }

    @Test
    public void initialIsTheFirstLetterOrDigitInUppercase() {
        assertEquals("G", Validators.initialOf("grimm"));
        assertEquals("Ș", Validators.initialOf("ștefan"));
        assertEquals("A", Validators.initialOf("._ana"));
        assertEquals("7", Validators.initialOf("7samurai"));
        assertEquals("?", Validators.initialOf("..."));
    }

    @Test
    public void confirmationMustMatchPassword() {
        assertEquals(R.string.error_password_confirmation_required,
                Validators.validatePasswordConfirmation("secret1", ""));
        assertEquals(R.string.error_passwords_do_not_match,
                Validators.validatePasswordConfirmation("secret1", "secret2"));
        assertEquals(Validators.VALID, Validators.validatePasswordConfirmation("secret1", "secret1"));
    }

    @Test
    public void displayNameRules() {
        assertEquals(R.string.error_name_required, Validators.validateDisplayName(" "));
        assertEquals(R.string.error_name_length, Validators.validateDisplayName("Al"));
        assertEquals(R.string.error_name_length,
                Validators.validateDisplayName("Un nume mult prea lung pentru clasament"));
        assertEquals(R.string.error_name_characters, Validators.validateDisplayName("Ana<script>"));
        assertEquals(Validators.VALID, Validators.validateDisplayName("Ștefan_99"));
        assertEquals(Validators.VALID, Validators.validateDisplayName("Ana Maria"));
    }
}
