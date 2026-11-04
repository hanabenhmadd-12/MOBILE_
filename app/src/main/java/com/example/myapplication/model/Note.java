package com.example.myapplication.model;

/**
 * Classe modèle représentant une note attribuable par un enseignant à un étudiant dans une matière.
 */
public class Note {
    private String id;
    private String idEtudiant;
    private String nomEtudiant;
    private String matiere;
    private String filiere;
    private double valeur; // Note sur 20
    private String idEnseignant;
    private long date;

    // Constructeur vide requis pour Firestore
    public Note() {
    }

    // Constructeur complet
    public Note(String id, String idEtudiant, String nomEtudiant, String matiere, String filiere, double valeur, String idEnseignant, long date) {
        this.id = id;
        this.idEtudiant = idEtudiant;
        this.nomEtudiant = nomEtudiant;
        this.matiere = matiere;
        this.filiere = filiere;
        this.valeur = valeur;
        this.idEnseignant = idEnseignant;
        this.date = date;
    }

    // Getters et Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdEtudiant() {
        return idEtudiant;
    }

    public void setIdEtudiant(String idEtudiant) {
        this.idEtudiant = idEtudiant;
    }

    public String getNomEtudiant() {
        return nomEtudiant;
    }

    public void setNomEtudiant(String nomEtudiant) {
        this.nomEtudiant = nomEtudiant;
    }

    public String getMatiere() {
        return matiere;
    }

    public void setMatiere(String matiere) {
        this.matiere = matiere;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public double getValeur() {
        return valeur;
    }

    public void setValeur(double valeur) {
        this.valeur = valeur;
    }

    public String getIdEnseignant() {
        return idEnseignant;
    }

    public void setIdEnseignant(String idEnseignant) {
        this.idEnseignant = idEnseignant;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
}