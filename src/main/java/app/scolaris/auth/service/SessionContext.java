package app.scolaris.auth.service;

import app.scolaris.auth.model.Utilisateur;

public class SessionContext {
    private static Utilisateur currentUser;

    public static void setCurrentUser(Utilisateur user) {
        currentUser = user;
    }

    public static Utilisateur getCurrentUser() {
        return currentUser;
    }

    public static void clear() {
        currentUser = null;
    }
}