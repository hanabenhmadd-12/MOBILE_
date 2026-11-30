package com.example.myapplication.model;

/**
 * Classe modèle représentant un compte rendu de TP rendu par un étudiant,
 * avec support de l'évaluation du professeur (note sur 20, feedback/commentaires, statut).
 */
public class CompteRendu {
    private String id;
    private String idEtudiant;
    private String nomEtudiant;
    private String idDocument;
    private String titreDocument;
    private String url;
    private long date;
    private double note; // -1.0 si non encore noté
    private String commentaire; // Appréciation du professeur
    private String statut; // "EN_ATTENTE" ou "NOTE"
    private long dateNotation; // Date de notation
    private String descriptionEtudiant; // Remarque de l'étudiant
    private String matiere;
    private String filiere;

    // Constructeur vide requis par Firestore
    public CompteRendu() {
        this.note = -1.0;
        this.statut = "EN_ATTENTE";
        this.commentaire = "";
        this.descriptionEtudiant = "";
        this.matiere = "";
        this.filiere = "";
    }

    // Constructeur initial pour compatibilité
    public CompteRendu(String id, String idEtudiant, String nomEtudiant, String idDocument, String titreDocument, String url, long date) {
        this(id, idEtudiant, nomEtudiant, idDocument, titreDocument, url, date, -1.0, "", "EN_ATTENTE", 0L, "", "", "");
    }

    // Constructeur complet
    public CompteRendu(String id, String idEtudiant, String nomEtudiant, String idDocument, String titreDocument,
                       String url, long date, double note, String commentaire, String statut,
                       long dateNotation, String descriptionEtudiant, String matiere, String filiere) {
        this.id = id;
        this.idEtudiant = idEtudiant;
        this.nomEtudiant = nomEtudiant;
        this.idDocument = idDocument;
        this.titreDocument = titreDocument;
        this.url = url;
        this.date = date;
        this.note = note;
        this.commentaire = commentaire != null ? commentaire : "";
        this.statut = statut != null ? statut : (note >= 0 ? "NOTE" : "EN_ATTENTE");
        this.dateNotation = dateNotation;
        this.descriptionEtudiant = descriptionEtudiant != null ? descriptionEtudiant : "";
        this.matiere = matiere != null ? matiere : "";
        this.filiere = filiere != null ? filiere : "";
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

    public double getNote() {
        return note;
    }

    public void setNote(double note) {
        this.note = note;
        if (note >= 0) {
            this.statut = "NOTE";
        }
    }

    public String getCommentaire() {
        return commentaire != null ? commentaire : "";
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public String getStatut() {
        return statut != null ? statut : (note >= 0 ? "NOTE" : "EN_ATTENTE");
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public long getDateNotation() {
        return dateNotation;
    }

    public void setDateNotation(long dateNotation) {
        this.dateNotation = dateNotation;
    }

    public String getDescriptionEtudiant() {
        return descriptionEtudiant != null ? descriptionEtudiant : "";
    }

    public void setDescriptionEtudiant(String descriptionEtudiant) {
        this.descriptionEtudiant = descriptionEtudiant;
    }

    public String getMatiere() {
        return matiere != null ? matiere : "";
    }

    public void setMatiere(String matiere) {
        this.matiere = matiere;
    }

    public String getFiliere() {
        return filiere != null ? filiere : "";
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    @com.google.firebase.firestore.Exclude
    public boolean isNote() {
        return "NOTE".equalsIgnoreCase(statut) || note >= 0;
    }
}
