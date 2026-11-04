package com.example.myapplication.model;

/**
 * Classe modèle représentant un document pédagogique (Cours ou TP) publié par un enseignant.
 */
public class Document {
    private String id;
    private String titre;
    private String type; // "Cours" ou "TP"
    private String matiere;
    private String filiere;
    private String url;
    private String idEnseignant;
    private String nomEnseignant;
    private long date; // Timestamp Unix millisecondes

    // Constructeur vide requis par Firebase Firestore
    public Document() {
    }

    // Constructeur complet
    public Document(String id, String titre, String type, String matiere, String filiere, String url, String idEnseignant, String nomEnseignant, long date) {
        this.id = id;
        this.titre = titre;
        this.type = type;
        this.matiere = matiere;
        this.filiere = filiere;
        this.url = url;
        this.idEnseignant = idEnseignant;
        this.nomEnseignant = nomEnseignant;
        this.date = date;
    }

    // Getters et Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getIdEnseignant() {
        return idEnseignant;
    }

    public void setIdEnseignant(String idEnseignant) {
        this.idEnseignant = idEnseignant;
    }

    public String getNomEnseignant() {
        return nomEnseignant;
    }

    public void setNomEnseignant(String nomEnseignant) {
        this.nomEnseignant = nomEnseignant;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
}