package com.example.myapplication.model;

/**
 * Classe modèle de base représentant un utilisateur du système UniConnect FSS.
 */
public class Utilisateur {
    private String uid;
    private String nom;
    private String email;
    private String role; // "etudiant" ou "enseignant"

    // Constructeur vide requis pour la désérialisation Firebase Firestore
    public Utilisateur() {
    }

    // Constructeur complet
    public Utilisateur(String uid, String nom, String email, String role) {
        this.uid = uid;
        this.nom = nom;
        this.email = email;
        this.role = role;
    }

    // Getters et Setters
    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}