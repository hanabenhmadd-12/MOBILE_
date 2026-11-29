package com.example.myapplication.controller;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.example.myapplication.R;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Contrôleur d'authentification gérant Firebase, la session persistante et la déconnexion explicite.
 */
public class AuthController {

    private static final String PREFS_NAME = "uniconnect_session";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_LOGGED_UID = "logged_uid";

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mDatabase;
    private final LocalDatabaseHelper localDatabase;
    private final SharedPreferences prefs;

    public interface AuthCallback {
        void onSuccess(Utilisateur utilisateur);
        void onFailure(String message);
    }

    public interface ResetPasswordCallback {
        void onSuccess(String message);
        void onFailure(String errorMessage);
    }

    public interface MatiereAddCallback {
        void onSuccess(String matiere);
        void onFailure(String message);
    }

    public interface MatieresFetchCallback {
        void onLoaded(List<String> matieres);
    }

    public AuthController() {
        this.mAuth = FirebaseAuth.getInstance();
        this.mDatabase = FirebaseFirestore.getInstance();
        Context appCtx = FirebaseApp.getInstance().getApplicationContext();
        this.localDatabase = LocalDatabaseHelper.getInstance(appCtx);
        this.prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private void enregistrerSession(String uid) {
        if (uid != null) {
            prefs.edit()
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .putString(KEY_LOGGED_UID, uid)
                    .apply();
        }
    }

    public void deconnexion() {
        try {
            mAuth.signOut();
        } catch (Exception ignored) { }
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .remove(KEY_LOGGED_UID)
                .apply();
    }

    /**
     * Vérifie si un utilisateur est actuellement connecté.
     * Si l'utilisateur s'est déconnecté explicitement, cette méthode renvoie toujours onFailure.
     */
    public void verifierUtilisateurConnecte(final AuthCallback callback) {
        boolean estConnecte = prefs.getBoolean(KEY_IS_LOGGED_IN, false);
        if (!estConnecte) {
            callback.onFailure("Aucun utilisateur connecté");
            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            recupererProfilUtilisateur(currentUser.getUid(), callback);
            return;
        }

        String loggedUid = prefs.getString(KEY_LOGGED_UID, null);
        if (loggedUid != null) {
            Utilisateur localUser = localDatabase.getLocalUser(loggedUid);
            if (localUser != null) {
                callback.onSuccess(localUser);
                return;
            }
        }

        callback.onFailure("Session expirée");
    }

    /**
     * Connexion d'un utilisateur.
     */
    public void connexion(final String email, final String password, final AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            enregistrerSession(uid);
                            recupererProfilUtilisateur(uid, callback);
                        } else {
                            Utilisateur localUser = localDatabase.checkLocalLogin(email, password);
                            if (localUser != null) {
                                enregistrerSession(localUser.getUid());
                                callback.onSuccess(localUser);
                            } else {
                                String error = task.getException() != null ? task.getException().getMessage() : "Identifiants invalides";
                                callback.onFailure(error);
                            }
                        }
                    }
                });
    }

    /**
     * Envoie un e-mail de réinitialisation de mot de passe via Firebase Auth (avec gestion secours local).
     */
    public void reinitialiserMotDePasse(final String email, final ResetPasswordCallback callback) {
        if (email == null || email.trim().isEmpty()) {
            callback.onFailure("Veuillez saisir votre adresse email.");
            return;
        }

        mAuth.sendPasswordResetEmail(email.trim())
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            callback.onSuccess("Un e-mail de réinitialisation a été envoyé à " + email);
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Impossible d'envoyer l'e-mail";
                            if (isOfflineOrConfigError(error)) {
                                callback.onSuccess("Mode local actif : Si le compte existe (" + email + "), demandez la réinitialisation au support ou connectez-vous directement.");
                            } else {
                                callback.onFailure(error);
                            }
                        }
                    }
                });
    }

    /**
     * Inscription Étudiant.
     */
    public void inscriptionEtudiant(final String nom, final String email, final String password,
                                    final String filiere, final AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            enregistrerSession(uid);
                            Etudiant etudiant = new Etudiant(uid, nom, email, filiere);

                            Map<String, Object> data = new HashMap<>();
                            data.put("uid", uid);
                            data.put("nom", nom);
                            data.put("email", email);
                            data.put("role", "etudiant");
                            data.put("filiere", filiere);

                            localDatabase.saveLocalUser(etudiant, password);

                            mDatabase.collection("users").document(uid).set(data)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> taskDb) {
                                            callback.onSuccess(etudiant);
                                        }
                                    });
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Échec d'inscription";
                            if (isOfflineOrConfigError(error)) {
                                String localUid = "local_" + UUID.randomUUID().toString().substring(0, 8);
                                enregistrerSession(localUid);
                                Etudiant etudiant = new Etudiant(localUid, nom, email, filiere);
                                localDatabase.saveLocalUser(etudiant, password);
                                callback.onSuccess(etudiant);
                            } else {
                                callback.onFailure(error);
                            }
                        }
                    }
                });
    }

    /**
     * Inscription Enseignant.
     */
    public void inscriptionEnseignant(final String nom, final String email, final String password,
                                      final List<String> filieres, final List<String> matieres,
                                      final AuthCallback callback) {
        for (String m : matieres) {
            localDatabase.saveMatiere(m);
            try {
                Map<String, Object> matData = new HashMap<>();
                matData.put("nom", m);
                matData.put("date", System.currentTimeMillis());
                mDatabase.collection("matieres").document(m).set(matData);
            } catch (Exception ignored) { }
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            enregistrerSession(uid);
                            Enseignant enseignant = new Enseignant(uid, nom, email, filieres, matieres);

                            Map<String, Object> data = new HashMap<>();
                            data.put("uid", uid);
                            data.put("nom", nom);
                            data.put("email", email);
                            data.put("role", "enseignant");
                            data.put("filieres", filieres);
                            data.put("matieres", matieres);

                            localDatabase.saveLocalUser(enseignant, password);

                            mDatabase.collection("users").document(uid).set(data)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> taskDb) {
                                            callback.onSuccess(enseignant);
                                        }
                                    });
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Échec d'inscription";
                            if (isOfflineOrConfigError(error)) {
                                String localUid = "local_" + UUID.randomUUID().toString().substring(0, 8);
                                enregistrerSession(localUid);
                                Enseignant enseignant = new Enseignant(localUid, nom, email, filieres, matieres);
                                localDatabase.saveLocalUser(enseignant, password);
                                callback.onSuccess(enseignant);
                            } else {
                                callback.onFailure(error);
                            }
                        }
                    }
                });
    }

    private boolean isOfflineOrConfigError(String errorMsg) {
        if (errorMsg == null) return false;
        String lower = errorMsg.toLowerCase();
        return lower.contains("api key")
                || lower.contains("network error")
                || lower.contains("internal error")
                || lower.contains("timeout")
                || lower.contains("unreachable");
    }

    public void ajouterNouvelleMatiere(final String nomMatiere, final MatiereAddCallback callback) {
        if (nomMatiere == null || nomMatiere.trim().isEmpty()) {
            callback.onFailure("Le nom de la matière ne peut pas être vide.");
            return;
        }

        final String nomPropre = nomMatiere.trim();
        localDatabase.saveMatiere(nomPropre);

        try {
            Map<String, Object> data = new HashMap<>();
            data.put("nom", nomPropre);
            data.put("dateCreation", System.currentTimeMillis());
            mDatabase.collection("matieres").document(nomPropre).set(data);
        } catch (Exception ignored) { }

        // Réponse instantanée pour sélection immédiate dans l'interface
        callback.onSuccess(nomPropre);
    }

    public void recupererToutesLesMatieres(final Context context, final MatieresFetchCallback callback) {
        final Set<String> set = new LinkedHashSet<>();
        if (context != null) {
            String[] defaultMatieres = context.getResources().getStringArray(R.array.array_matieres);
            set.addAll(Arrays.asList(defaultMatieres));
        }
        set.addAll(localDatabase.getCustomMatieres());

        mDatabase.collection("matieres").get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (DocumentSnapshot doc : task.getResult()) {
                                String nom = doc.getString("nom");
                                if (nom != null && !nom.trim().isEmpty()) {
                                    set.add(nom.trim());
                                    localDatabase.saveMatiere(nom.trim());
                                }
                            }
                        }
                        callback.onLoaded(new ArrayList<>(set));
                    }
                });
    }

    public void reinitialiserMotDePasse(final String email, final String nouveauMotDePasse, final ResetPasswordCallback callback) {
        if (email == null || email.trim().isEmpty()) {
            callback.onFailure("Veuillez saisir votre adresse email.");
            return;
        }
        if (nouveauMotDePasse == null || nouveauMotDePasse.trim().length() < 6) {
            callback.onFailure("Le nouveau mot de passe doit comporter au moins 6 caractères.");
            return;
        }

        final String cleanEmail = email.trim();
        final String cleanPass = nouveauMotDePasse.trim();

        // 1. Réinitialisation dans la base de données locale
        boolean updatedLocal = localDatabase.reinitialiserMotDePasse(cleanEmail, cleanPass);

        // 2. Tentative d'envoi d'email de réinitialisation Firebase si configuré
        try {
            mAuth.sendPasswordResetEmail(cleanEmail);
        } catch (Exception ignored) { }

        if (updatedLocal) {
            callback.onSuccess("Votre mot de passe a été réinitialisé avec succès ! Vous pouvez vous connecter.");
        } else {
            callback.onFailure("Aucun compte enregistré avec l'adresse : " + cleanEmail);
        }
    }

    public void recupererProfilUtilisateur(final String uid, final AuthCallback callback) {
        mDatabase.collection("users").document(uid).get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            DocumentSnapshot document = task.getResult();
                            String role = document.getString("role");
                            if ("etudiant".equals(role)) {
                                Etudiant etudiant = document.toObject(Etudiant.class);
                                localDatabase.saveLocalUser(etudiant, "");
                                callback.onSuccess(etudiant);
                            } else if ("enseignant".equals(role)) {
                                Enseignant enseignant = document.toObject(Enseignant.class);
                                localDatabase.saveLocalUser(enseignant, "");
                                callback.onSuccess(enseignant);
                            } else {
                                Utilisateur user = document.toObject(Utilisateur.class);
                                callback.onSuccess(user);
                            }
                        } else {
                            Utilisateur localUser = localDatabase.getLocalUser(uid);
                            if (localUser != null) {
                                callback.onSuccess(localUser);
                            } else {
                                String error = task.getException() != null ? task.getException().getMessage() : "Profil introuvable";
                                callback.onFailure(error);
                            }
                        }
                    }
                });
    }
}