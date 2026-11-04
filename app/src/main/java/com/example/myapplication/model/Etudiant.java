package com.example.myapplication.model;

/**
 * Classe modèle représentant un Étudiant inscrit dans une filière unique.
 */
public class Etudiant extends Utilisateur {
    private String filiere;

    // Constructeur vide requis pour Firestore
    public Etudiant() {
        super();
    }

    // Constructeur complet
    public Etudiant(String uid, String nom, String email, String filiere) {
        super(uid, nom, email, "etudiant");
        this.filiere = filiere;
    }

    // Getter et Setter
    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }
}