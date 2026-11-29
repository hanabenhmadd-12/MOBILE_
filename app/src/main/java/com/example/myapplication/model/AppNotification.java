package com.example.myapplication.model;

/**
 * Modèle pour les notifications du centre de notifications de l'application UniConnect FSS.
 */
public class AppNotification {
    private String id;
    private String titre;
    private String message;
    private String type; // COURS, TP, CR, NOTE, MESSAGE
    private long date;
    private boolean lu;
    private String roleCible; // "etudiant", "enseignant", "all"
    private String userId;

    public AppNotification() {
    }

    public AppNotification(String id, String titre, String message, String type, long date, boolean lu, String roleCible, String userId) {
        this.id = id;
        this.titre = titre;
        this.message = message;
        this.type = type;
        this.date = date;
        this.lu = lu;
        this.roleCible = roleCible;
        this.userId = userId;
    }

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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public boolean isLu() {
        return lu;
    }

    public void setLu(boolean lu) {
        this.lu = lu;
    }

    public String getRoleCible() {
        return roleCible;
    }

    public void setRoleCible(String roleCible) {
        this.roleCible = roleCible;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
