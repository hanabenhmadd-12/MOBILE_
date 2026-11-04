package com.example.myapplication.model;

/**
 * Classe modèle représentant un compte rendu rendu par un étudiant pour un cours ou TP.
 */
public class CompteRendu {
    private String id;
    private String idEtudiant;
    private String nomEtudiant;
    private String idDocument;
    private String titreDocument;
    private String url;
    private long date;

    // Constructeur vide requis par Firestore
    public CompteRendu() {
    }

    // Constructeur complet
    public CompteRendu(String id, String idEtudiant, String nomEtudiant, String idDocument, String titreDocument, String url, long date) {
        this.id = id;
        this.idEtudiant = idEtudiant;
        this.nomEtudiant = nomEtudiant;
        this.idDocument = idDocument;
        this.titreDocument = titreDocument;
        this.url = url;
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

    public String getIdDocument() {
        return idDocument;
    }

    public void setIdDocument(String idDocument) {
        this.idDocument = idDocument;
    }

    public String getTitreDocument() {
        return titreDocument;
    }

    public void setTitreDocument(String titreDocument) {
        this.titreDocument = titreDocument;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
}