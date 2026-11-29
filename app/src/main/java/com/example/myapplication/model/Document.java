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
    private String description;
    private String dateLimite;

    // Constructeur vide requis par Firebase Firestore
    public Document() {
    }

    // Constructeur complet originel
    public Document(String id, String titre, String type, String matiere, String filiere, String url, String idEnseignant, String nomEnseignant, long date) {
        this(id, titre, type, matiere, filiere, url, idEnseignant, nomEnseignant, date, "", "");
    }

    // Constructeur enrichi avec description et date limite pour les TP
    public Document(String id, String titre, String type, String matiere, String filiere, String url, String idEnseignant, String nomEnseignant, long date, String description, String dateLimite) {
        this.id = id;
        this.titre = titre;
        this.type = type;
        this.matiere = matiere;
        this.filiere = filiere;
        this.url = url;
        this.idEnseignant = idEnseignant;
        this.nomEnseignant = nomEnseignant;
        this.date = date;
        this.description = description != null ? description : "";
        this.dateLimite = dateLimite != null ? dateLimite : "";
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

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDateLimite() {
        return dateLimite != null ? dateLimite : "";
    }

    public void setDateLimite(String dateLimite) {
        this.dateLimite = dateLimite;
    }
}
