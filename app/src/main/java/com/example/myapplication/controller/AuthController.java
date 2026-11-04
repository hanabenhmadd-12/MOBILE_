package com.example.myapplication.controller;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur gérant toutes les opérations d'authentification et de gestion de profil utilisateur avec Firebase.
 */
public class AuthController {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mDatabase;

    /**
     * Interface de Callback pour informer les Activities du résultat des opérations réseau.
     */
    public interface AuthCallback {
        void onSuccess(Utilisateur utilisateur);
        void onFailure(String message);
    }

    public AuthController() {
        this.mAuth = FirebaseAuth.getInstance();
        this.mDatabase = FirebaseFirestore.getInstance();
    }

    /**
     * Vérifie si un utilisateur est déjà connecté et charge son profil Firestore.
     */
    public void verifierUtilisateurConnecte(final AuthCallback callback) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            callback.onFailure("Aucun utilisateur connecté");
            return;
        }
        recupererProfilUtilisateur(currentUser.getUid(), callback);
    }

    /**
     * Connecte un utilisateur existant avec son email et mot de passe.
     */
    public void connexion(String email, String password, final AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            recupererProfilUtilisateur(uid, callback);
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Erreur de connexion";
                            callback.onFailure(error);
                        }
                    }
                });
    }

    /**
     * Inscription d'un Étudiant dans Firebase Auth et enregistrement de sa filière dans Firestore.
     */
    public void inscriptionEtudiant(final String nom, final String email, String password, final String filiere, final AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            Etudiant etudiant = new Etudiant(uid, nom, email, filiere);

                            Map<String, Object> data = new HashMap<>();
                            data.put("uid", uid);
                            data.put("nom", nom);
                            data.put("email", email);
                            data.put("role", "etudiant");
                            data.put("filiere", filiere);

                            mDatabase.collection("users").document(uid).set(data)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> taskDb) {
                                            if (taskDb.isSuccessful()) {
                                                callback.onSuccess(etudiant);
                                            } else {
                                                String err = taskDb.getException() != null ? taskDb.getException().getMessage() : "Erreur Firestore";
                                                callback.onFailure(err);
                                            }
                                        }
                                    });
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Erreur lors de la création du compte";
                            callback.onFailure(error);
                        }
                    }
                });
    }

    /**
     * Inscription d'un Enseignant dans Firebase Auth et enregistrement de ses filières et matières dans Firestore.
     */
    public void inscriptionEnseignant(final String nom, final String email, String password, final List<String> filieres, final List<String> matieres, final AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            Enseignant enseignant = new Enseignant(uid, nom, email, filieres, matieres);

                            Map<String, Object> data = new HashMap<>();
                            data.put("uid", uid);
                            data.put("nom", nom);
                            data.put("email", email);
                            data.put("role", "enseignant");
                            data.put("filieres", filieres);
                            data.put("matieres", matieres);

                            mDatabase.collection("users").document(uid).set(data)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> taskDb) {
                                            if (taskDb.isSuccessful()) {
                                                callback.onSuccess(enseignant);
                                            } else {
                                                String err = taskDb.getException() != null ? taskDb.getException().getMessage() : "Erreur Firestore";
                                                callback.onFailure(err);
                                            }
                                        }
                                    });
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Erreur lors de la création du compte";
                            callback.onFailure(error);
                        }
                    }
                });
    }

    /**
     * Récupère le profil Firestore correspondant à l'UID de l'utilisateur.
     */
    public void recupererProfilUtilisateur(String uid, final AuthCallback callback) {
        mDatabase.collection("users").document(uid).get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            DocumentSnapshot document = task.getResult();
                            String role = document.getString("role");
                            if ("etudiant".equals(role)) {
                                Etudiant etudiant = document.toObject(Etudiant.class);
                                callback.onSuccess(etudiant);
                            } else if ("enseignant".equals(role)) {
                                Enseignant enseignant = document.toObject(Enseignant.class);
                                callback.onSuccess(enseignant);
                            } else {
                                Utilisateur user = document.toObject(Utilisateur.class);
                                callback.onSuccess(user);
                            }
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Profil introuvable dans Firestore";
                            callback.onFailure(error);
                        }
                    }
                });
    }

    /**
     * Déconnecte l'utilisateur actuel.
     */
    public void deconnexion() {
        mAuth.signOut();
    }
}