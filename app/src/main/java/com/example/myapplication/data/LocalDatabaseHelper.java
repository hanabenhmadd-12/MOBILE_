package com.example.myapplication.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.myapplication.model.AppNotification;
import com.example.myapplication.model.CompteRendu;
import com.example.myapplication.model.Document;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Message;
import com.example.myapplication.model.Note;
import com.example.myapplication.model.Utilisateur;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cache SQLite local des données de l'application UniConnect FSS.
 * Supporte la persistance hors-ligne des documents, comptes rendus avec notes du professeur,
 * et le centre de notifications in-app.
 */
public final class LocalDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "uniconnect_cache.db";
    private static final int DATABASE_VERSION = 4;
    private static LocalDatabaseHelper instance;

    public static synchronized LocalDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new LocalDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private LocalDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        seedDefaultDataIfNeeded(db);
    }

    private void createTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS documents_cache (" +
                "id TEXT PRIMARY KEY, titre TEXT, type TEXT, matiere TEXT, filiere TEXT, " +
                "url TEXT, enseignant_id TEXT, enseignant_nom TEXT, date INTEGER, " +
                "description TEXT, date_limite TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS notes_cache (" +
                "id TEXT PRIMARY KEY, etudiant_id TEXT, etudiant_nom TEXT, matiere TEXT, " +
                "filiere TEXT, valeur REAL, enseignant_id TEXT, date INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS comptes_rendus_cache (" +
                "id TEXT PRIMARY KEY, etudiant_id TEXT, etudiant_nom TEXT, document_id TEXT, " +
                "document_titre TEXT, url TEXT, date INTEGER, note REAL, commentaire TEXT, " +
                "statut TEXT, date_notation INTEGER, description_etudiant TEXT, matiere TEXT, filiere TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS messages_cache (" +
                "id TEXT PRIMARY KEY, expediteur_id TEXT, expediteur_nom TEXT, " +
                "destinataire_id TEXT, destinataire_nom TEXT, texte TEXT, date INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS matieres_cache (nom TEXT PRIMARY KEY, date INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS users_cache (" +
                "uid TEXT PRIMARY KEY, nom TEXT, email TEXT, role TEXT, filiere TEXT, " +
                "filieres TEXT, matieres TEXT, password TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS notifications_cache (" +
                "id TEXT PRIMARY KEY, titre TEXT, message TEXT, type TEXT, date INTEGER, " +
                "lu INTEGER, role_cible TEXT, user_id TEXT)");
    }

    private void migrateIfColumnsMissing(SQLiteDatabase db) {
        try {
            // documents_cache
            db.execSQL("ALTER TABLE documents_cache ADD COLUMN description TEXT");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE documents_cache ADD COLUMN date_limite TEXT");
        } catch (Exception ignored) {}

        // comptes_rendus_cache
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN note REAL");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN commentaire TEXT");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN statut TEXT");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN date_notation INTEGER");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN description_etudiant TEXT");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN matiere TEXT");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE comptes_rendus_cache ADD COLUMN filiere TEXT");
        } catch (Exception ignored) {}

        // notifications_cache
        db.execSQL("CREATE TABLE IF NOT EXISTS notifications_cache (" +
                "id TEXT PRIMARY KEY, titre TEXT, message TEXT, type TEXT, date INTEGER, " +
                "lu INTEGER, role_cible TEXT, user_id TEXT)");
    }

    private void seedDefaultDataIfNeeded(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM matieres_cache", null);
        boolean isEmpty = true;
        if (c != null) {
            if (c.moveToFirst() && c.getInt(0) > 0) {
                isEmpty = false;
            }
            c.close();
        }

        if (isEmpty) {
            long now = System.currentTimeMillis();

            // 1. Matières par défaut
            List<String> defaultMatieres = Arrays.asList(
                    "Développement Mobile", "Analyse de Données", "Sécurité Informatique",
                    "Apprentissage Automatique", "Réseaux", "Génie Logiciel"
            );
            for (String m : defaultMatieres) {
                ContentValues v = new ContentValues();
                v.put("nom", m);
                v.put("date", now);
                db.insertWithOnConflict("matieres_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        createTables(db);
        migrateIfColumnsMissing(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        createTables(db);
        migrateIfColumnsMissing(db);
    }

    /* ================= GESTION DES MATIERES ================= */

    public void saveMatiere(String nomMatiere) {
        if (nomMatiere == null || nomMatiere.trim().isEmpty()) return;
        ContentValues v = new ContentValues();
        v.put("nom", nomMatiere.trim());
        v.put("date", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("matieres_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<String> getCustomMatieres() {
        List<String> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("matieres_cache", new String[]{"nom"}, null, null, null, null, "nom ASC");
        if (c != null) {
            while (c.moveToNext()) {
                result.add(c.getString(0));
            }
            c.close();
        }
        return result;
    }

    /* ================= GESTION DES UTILISATEURS ================= */

    public void saveLocalUser(Utilisateur u, String password) {
        if (u == null) return;
        ContentValues v = new ContentValues();
        v.put("uid", u.getUid());
        v.put("nom", u.getNom());
        v.put("email", u.getEmail());
        v.put("role", u.getRole());
        v.put("password", password != null ? password : "");

        if (u instanceof Etudiant) {
            v.put("filiere", ((Etudiant) u).getFiliere());
        } else if (u instanceof Enseignant) {
            Enseignant e = (Enseignant) u;
            v.put("filieres", e.getFilieres() != null ? String.join(";;;", e.getFilieres()) : "");
            v.put("matieres", e.getMatieres() != null ? String.join(";;;", e.getMatieres()) : "");
        }
        getWritableDatabase().insertWithOnConflict("users_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Utilisateur checkLocalLogin(String email, String password) {
        Cursor c = getReadableDatabase().query("users_cache", null, "email=? AND password=?", new String[]{email, password}, null, null, null);
        Utilisateur user = null;
        if (c != null && c.moveToFirst()) {
            user = parseUserFromCursor(c);
            c.close();
        }
        return user;
    }

    public boolean reinitialiserMotDePasse(String email, String nouveauMotDePasse) {
        if (email == null || nouveauMotDePasse == null) return false;
        ContentValues v = new ContentValues();
        v.put("password", nouveauMotDePasse.trim());
        int updated = getWritableDatabase().update("users_cache", v, "LOWER(email)=?", new String[]{email.trim().toLowerCase()});
        return updated > 0;
    }

    public boolean utilisateurExiste(String email) {
        if (email == null) return false;
        Cursor c = getReadableDatabase().query("users_cache", new String[]{"uid"}, "LOWER(email)=?", new String[]{email.trim().toLowerCase()}, null, null, null);
        boolean exists = c != null && c.moveToFirst();
        if (c != null) c.close();
        return exists;
    }

    public Utilisateur getLocalUser(String uid) {
        Cursor c = getReadableDatabase().query("users_cache", null, "uid=?", new String[]{uid}, null, null, null);
        Utilisateur user = null;
        if (c != null && c.moveToFirst()) {
            user = parseUserFromCursor(c);
            c.close();
        }
        return user;
    }

    public Utilisateur getLatestUser() {
        Cursor c = getReadableDatabase().query("users_cache", null, null, null, null, null, "rowid DESC", "1");
        Utilisateur user = null;
        if (c != null && c.moveToFirst()) {
            user = parseUserFromCursor(c);
            c.close();
        }
        return user;
    }

    public List<Utilisateur> getAllUsersByRole(String targetRole) {
        List<Utilisateur> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query("users_cache", null, "role=?", new String[]{targetRole}, null, null, "nom ASC");
        if (c != null) {
            while (c.moveToNext()) {
                list.add(parseUserFromCursor(c));
            }
            c.close();
        }
        return list;
    }

    private Utilisateur parseUserFromCursor(Cursor c) {
        String uid = c.getString(c.getColumnIndexOrThrow("uid"));
        String nom = c.getString(c.getColumnIndexOrThrow("nom"));
        String email = c.getString(c.getColumnIndexOrThrow("email"));
        String role = c.getString(c.getColumnIndexOrThrow("role"));

        if ("etudiant".equals(role)) {
            String filiere = c.getString(c.getColumnIndexOrThrow("filiere"));
            return new Etudiant(uid, nom, email, filiere);
        } else if ("enseignant".equals(role)) {
            String filieresStr = c.getString(c.getColumnIndexOrThrow("filieres"));
            String matieresStr = c.getString(c.getColumnIndexOrThrow("matieres"));
            List<String> fList = filieresStr != null && !filieresStr.isEmpty() ?
                    new ArrayList<>(Arrays.asList(filieresStr.split(";;;"))) : new ArrayList<>();
            List<String> mList = matieresStr != null && !matieresStr.isEmpty() ?
                    new ArrayList<>(Arrays.asList(matieresStr.split(";;;"))) : new ArrayList<>();
            return new Enseignant(uid, nom, email, fList, mList);
        }
        return new Utilisateur(uid, nom, email, role);
    }

    /* ================= DOCUMENTS (COURS & TP) ================= */

    public void saveDocument(Document d) {
        ContentValues v = new ContentValues();
        v.put("id", d.getId());
        v.put("titre", d.getTitre());
        v.put("type", d.getType());
        v.put("matiere", d.getMatiere());
        v.put("filiere", d.getFiliere());
        v.put("url", d.getUrl());
        v.put("enseignant_id", d.getIdEnseignant());
        v.put("enseignant_nom", d.getNomEnseignant());
        v.put("date", d.getDate());
        v.put("description", d.getDescription());
        v.put("date_limite", d.getDateLimite());
        getWritableDatabase().insertWithOnConflict("documents_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Document> getDocuments(String column, String value) {
        List<Document> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("documents_cache", null, column + "=?", new String[]{value}, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                String id = c.getString(c.getColumnIndexOrThrow("id"));
                String titre = c.getString(c.getColumnIndexOrThrow("titre"));
                String type = c.getString(c.getColumnIndexOrThrow("type"));
                String matiere = c.getString(c.getColumnIndexOrThrow("matiere"));
                String filiere = c.getString(c.getColumnIndexOrThrow("filiere"));
                String url = c.getString(c.getColumnIndexOrThrow("url"));
                String enseignantId = c.getString(c.getColumnIndexOrThrow("enseignant_id"));
                String enseignantNom = c.getString(c.getColumnIndexOrThrow("enseignant_nom"));
                long date = c.getLong(c.getColumnIndexOrThrow("date"));
                int idxDesc = c.getColumnIndex("description");
                String desc = idxDesc != -1 ? c.getString(idxDesc) : "";
                int idxDl = c.getColumnIndex("date_limite");
                String dateLimite = idxDl != -1 ? c.getString(idxDl) : "";

                result.add(new Document(id, titre, type, matiere, filiere, url, enseignantId, enseignantNom, date, desc, dateLimite));
            }
            c.close();
        }
        return result;
    }

    /* ================= NOTES ================= */

    public void saveNote(Note n) {
        ContentValues v = new ContentValues();
        v.put("id", n.getId());
        v.put("etudiant_id", n.getIdEtudiant());
        v.put("etudiant_nom", n.getNomEtudiant());
        v.put("matiere", n.getMatiere());
        v.put("filiere", n.getFiliere());
        v.put("valeur", n.getValeur());
        v.put("enseignant_id", n.getIdEnseignant());
        v.put("date", n.getDate());
        getWritableDatabase().insertWithOnConflict("notes_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Note> getNotes(String selection, String[] args) {
        List<Note> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("notes_cache", null, selection, args, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                result.add(new Note(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getDouble(5), c.getString(6), c.getLong(7)));
            }
            c.close();
        }
        return result;
    }

    /* ================= COMPTES RENDUS AVEC NOTATION PROF ================= */

    public void saveCompteRendu(CompteRendu cr) {
        ContentValues v = new ContentValues();
        v.put("id", cr.getId());
        v.put("etudiant_id", cr.getIdEtudiant());
        v.put("etudiant_nom", cr.getNomEtudiant());
        v.put("document_id", cr.getIdDocument());
        v.put("document_titre", cr.getTitreDocument());
        v.put("url", cr.getUrl());
        v.put("date", cr.getDate());
        v.put("note", cr.getNote());
        v.put("commentaire", cr.getCommentaire());
        v.put("statut", cr.getStatut());
        v.put("date_notation", cr.getDateNotation());
        v.put("description_etudiant", cr.getDescriptionEtudiant());
        v.put("matiere", cr.getMatiere());
        v.put("filiere", cr.getFiliere());
        getWritableDatabase().insertWithOnConflict("comptes_rendus_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<CompteRendu> getComptesRendus() {
        List<CompteRendu> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("comptes_rendus_cache", null, null, null, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                String id = c.getString(c.getColumnIndexOrThrow("id"));
                String etudiantId = c.getString(c.getColumnIndexOrThrow("etudiant_id"));
                String etudiantNom = c.getString(c.getColumnIndexOrThrow("etudiant_nom"));
                String docId = c.getString(c.getColumnIndexOrThrow("document_id"));
                String docTitre = c.getString(c.getColumnIndexOrThrow("document_titre"));
                String url = c.getString(c.getColumnIndexOrThrow("url"));
                long date = c.getLong(c.getColumnIndexOrThrow("date"));

                int idxNote = c.getColumnIndex("note");
                double note = idxNote != -1 && !c.isNull(idxNote) ? c.getDouble(idxNote) : -1.0;

                int idxComm = c.getColumnIndex("commentaire");
                String commentaire = idxComm != -1 ? c.getString(idxComm) : "";

                int idxStatut = c.getColumnIndex("statut");
                String statut = idxStatut != -1 ? c.getString(idxStatut) : (note >= 0 ? "NOTE" : "EN_ATTENTE");

                int idxDateNot = c.getColumnIndex("date_notation");
                long dateNotation = idxDateNot != -1 ? c.getLong(idxDateNot) : 0L;

                int idxDescEt = c.getColumnIndex("description_etudiant");
                String descEtudiant = idxDescEt != -1 ? c.getString(idxDescEt) : "";

                int idxMat = c.getColumnIndex("matiere");
                String matiere = idxMat != -1 ? c.getString(idxMat) : "";

                int idxFil = c.getColumnIndex("filiere");
                String filiere = idxFil != -1 ? c.getString(idxFil) : "";

                result.add(new CompteRendu(id, etudiantId, etudiantNom, docId, docTitre, url, date,
                        note, commentaire, statut, dateNotation, descEtudiant, matiere, filiere));
            }
            c.close();
        }
        return result;
    }

    /**
     * Enregistre l'évaluation du professeur pour un compte rendu :
     * 1. Met à jour la table des comptes rendus (note, commentaire, statut = 'NOTE')
     * 2. Synchronise automatiquement la note dans le bulletin de l'étudiant (notes_cache)
     * 3. Génère une notification in-app pour l'étudiant
     */
    public boolean noterCompteRendu(String crId, double note, String commentaire) {
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("note", note);
        v.put("commentaire", commentaire);
        v.put("statut", "NOTE");
        v.put("date_notation", now);

        int updated = getWritableDatabase().update("comptes_rendus_cache", v, "id=?", new String[]{crId});
        if (updated > 0) {
            // Récupérer le compte rendu pour alimenter les notes et notifications
            Cursor c = getReadableDatabase().query("comptes_rendus_cache", null, "id=?", new String[]{crId}, null, null, null);
            if (c != null && c.moveToFirst()) {
                String etudiantId = c.getString(c.getColumnIndexOrThrow("etudiant_id"));
                String etudiantNom = c.getString(c.getColumnIndexOrThrow("etudiant_nom"));
                String docTitre = c.getString(c.getColumnIndexOrThrow("document_titre"));
                String matiere = c.getColumnIndex("matiere") != -1 ? c.getString(c.getColumnIndex("matiere")) : "Travaux Pratiques";
                String filiere = c.getColumnIndex("filiere") != -1 ? c.getString(c.getColumnIndex("filiere")) : "LSI1";
                if (matiere == null || matiere.isEmpty()) matiere = "Travaux Pratiques";

                // Sauvegarder dans notes_cache pour que l'étudiant voie sa note dans NotesActivity
                Note n = new Note("note_cr_" + crId, etudiantId, etudiantNom, matiere + " (TP)", filiere, note, "prof", now);
                saveNote(n);

                // Sauvegarder une notification pour l'étudiant
                AppNotification notif = new AppNotification(
                        "notif_cr_" + crId,
                        "TP Noté : " + docTitre,
                        "Votre compte rendu a été noté : " + String.format("%.2f", note) + "/20. " +
                                (commentaire != null && !commentaire.isEmpty() ? "Appréciation : " + commentaire : ""),
                        "NOTE",
                        now,
                        false,
                        "etudiant",
                        etudiantId
                );
                saveNotification(notif);

                c.close();
            }
            return true;
        }
        return false;
    }

    /* ================= NOTIFICATIONS IN-APP ================= */

    public void saveNotification(AppNotification notif) {
        if (notif == null) return;
        ContentValues v = new ContentValues();
        v.put("id", notif.getId());
        v.put("titre", notif.getTitre());
        v.put("message", notif.getMessage());
        v.put("type", notif.getType());
        v.put("date", notif.getDate());
        v.put("lu", notif.isLu() ? 1 : 0);
        v.put("role_cible", notif.getRoleCible());
        v.put("user_id", notif.getUserId());
        getWritableDatabase().insertWithOnConflict("notifications_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<AppNotification> getNotifications(String roleCible, String userId) {
        List<AppNotification> list = new ArrayList<>();
        String selection = "(role_cible=? OR role_cible='all') AND (user_id=? OR user_id='all' OR user_id IS NULL)";
        String[] args = new String[]{roleCible != null ? roleCible : "", userId != null ? userId : ""};

        Cursor c = getReadableDatabase().query("notifications_cache", null, selection, args, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                String id = c.getString(c.getColumnIndexOrThrow("id"));
                String titre = c.getString(c.getColumnIndexOrThrow("titre"));
                String msg = c.getString(c.getColumnIndexOrThrow("message"));
                String type = c.getString(c.getColumnIndexOrThrow("type"));
                long date = c.getLong(c.getColumnIndexOrThrow("date"));
                boolean lu = c.getInt(c.getColumnIndexOrThrow("lu")) == 1;
                String r = c.getString(c.getColumnIndexOrThrow("role_cible"));
                String u = c.getString(c.getColumnIndexOrThrow("user_id"));
                list.add(new AppNotification(id, titre, msg, type, date, lu, r, u));
            }
            c.close();
        }
        return list;
    }

    public int getUnreadNotificationsCount(String roleCible, String userId) {
        String selection = "(role_cible=? OR role_cible='all') AND (user_id=? OR user_id='all' OR user_id IS NULL) AND lu=0";
        String[] args = new String[]{roleCible != null ? roleCible : "", userId != null ? userId : ""};
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM notifications_cache WHERE " + selection, args);
        int count = 0;
        if (c != null) {
            if (c.moveToFirst()) count = c.getInt(0);
            c.close();
        }
        return count;
    }

    public void markAllNotificationsAsRead() {
        ContentValues v = new ContentValues();
        v.put("lu", 1);
        getWritableDatabase().update("notifications_cache", v, null, null);
    }

    /* ================= MESSAGES ================= */

    public void saveMessage(Message m) {
        ContentValues v = new ContentValues();
        v.put("id", m.getId());
        v.put("expediteur_id", m.getIdExpediteur());
        v.put("expediteur_nom", m.getNomExpediteur());
        v.put("destinataire_id", m.getIdDestinataire());
        v.put("destinataire_nom", m.getNomDestinataire());
        v.put("texte", m.getTexte());
        v.put("date", m.getDate());
        getWritableDatabase().insertWithOnConflict("messages_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Message> getMessages(String firstUserId, String secondUserId) {
        List<Message> result = new ArrayList<>();
        String where = "(expediteur_id=? AND destinataire_id=?) OR (expediteur_id=? AND destinataire_id=?)";
        Cursor c = getReadableDatabase().query("messages_cache", null, where, new String[]{firstUserId, secondUserId, secondUserId, firstUserId}, null, null, "date ASC");
        if (c != null) {
            while (c.moveToNext()) {
                result.add(new Message(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getLong(6)));
            }
            c.close();
        }
        return result;
    }
}
