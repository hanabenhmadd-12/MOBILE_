package com.example.myapplication.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Classe modèle représentant un Enseignant enseignant dans plusieurs filières et matières.
 */
public class Enseignant extends Utilisateur {
    private List<String> filieres;
    private List<String> matieres;

    // Constructeur vide requis pour Firestore
    public Enseignant() {
        super();
        this.filieres = new ArrayList<>();
        this.matieres = new ArrayList<>();
    }

    // Constructeur complet
    public Enseignant(String uid, String nom, String email, List<String> filieres, List<String> matieres) {
        super(uid, nom, email, "enseignant");
        this.filieres = filieres;
        this.matieres = matieres;
    }

    // Getters et Setters
    public List<String> getFilieres() {
        return filieres;
    }

    public void setFilieres(List<String> filieres) {
        this.filieres = filieres;
    }

    public List<String> getMatieres() {
        return matieres;
    }

    public void setMatieres(List<String> matieres) {
        this.matieres = matieres;
    }
}