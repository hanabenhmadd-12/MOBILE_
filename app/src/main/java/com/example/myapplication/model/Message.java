package com.example.myapplication.model;

/**
 * Classe modèle représentant un message instantané dans le système de messagerie temps réel.
 */
public class Message {
    private String id;
    private String idExpediteur;
    private String nomExpediteur;
    private String idDestinataire;
    private String nomDestinataire;
    private String texte;
    private long date;

    // Constructeur vide requis par Firestore
    public Message() {
    }

    // Constructeur complet
    public Message(String id, String idExpediteur, String nomExpediteur, String idDestinataire, String nomDestinataire, String texte, long date) {
        this.id = id;
        this.idExpediteur = idExpediteur;
        this.nomExpediteur = nomExpediteur;
        this.idDestinataire = idDestinataire;
        this.nomDestinataire = nomDestinataire;
        this.texte = texte;
        this.date = date;
    }

    // Getters et Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdExpediteur() {
        return idExpediteur;
    }

    public void setIdExpediteur(String idExpediteur) {
        this.idExpediteur = idExpediteur;
    }

    public String getNomExpediteur() {
        return nomExpediteur;
    }

    public void setNomExpediteur(String nomExpediteur) {
        this.nomExpediteur = nomExpediteur;
    }

    public String getIdDestinataire() {
        return idDestinataire;
    }

    public void setIdDestinataire(String idDestinataire) {
        this.idDestinataire = idDestinataire;
    }

    public String getNomDestinataire() {
        return nomDestinataire;
    }

    public void setNomDestinataire(String nomDestinataire) {
        this.nomDestinataire = nomDestinataire;
    }

    public String getTexte() {
        return texte;
    }

    public void setTexte(String texte) {
        this.texte = texte;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
}