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
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM users_cache", null);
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

            // 2. Enseignants
            ContentValues p1 = new ContentValues();
            p1.put("uid", "prof_1");
            p1.put("nom", "Prof. Slim Amor");
            p1.put("email", "slim.prof@fss.tn");
            p1.put("role", "enseignant");
            p1.put("filieres", "LSI1;;;LSI2");
            p1.put("matieres", "Développement Mobile;;;Génie Logiciel");
            p1.put("password", "123456");
            db.insertWithOnConflict("users_cache", null, p1, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues p2 = new ContentValues();
            p2.put("uid", "prof_2");
            p2.put("nom", "Prof. Fatma Gharbi");
            p2.put("email", "fatma.prof@fss.tn");
            p2.put("role", "enseignant");
            p2.put("filieres", "LSI1;;;LSI3");
            p2.put("matieres", "Analyse de Données;;;Sécurité Informatique");
            p2.put("password", "123456");
            db.insertWithOnConflict("users_cache", null, p2, SQLiteDatabase.CONFLICT_REPLACE);

            // 3. Étudiants
            ContentValues e1 = new ContentValues();
            e1.put("uid", "etudiant_1");
            e1.put("nom", "Mohamed Ben Ali");
            e1.put("email", "mohamed.etudiant@fss.tn");
            e1.put("role", "etudiant");
            e1.put("filiere", "LSI1");
            e1.put("password", "123456");
            db.insertWithOnConflict("users_cache", null, e1, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues e2 = new ContentValues();
            e2.put("uid", "etudiant_2");
            e2.put("nom", "Sarra Trabelsi");
            e2.put("email", "sarra.etudiant@fss.tn");
            e2.put("role", "etudiant");
            e2.put("filiere", "LSI1");
            e2.put("password", "123456");
            db.insertWithOnConflict("users_cache", null, e2, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues e3 = new ContentValues();
            e3.put("uid", "etudiant_3");
            e3.put("nom", "Ahmed Karray");
            e3.put("email", "ahmed.etudiant@fss.tn");
            e3.put("role", "etudiant");
            e3.put("filiere", "LSI2");
            e3.put("password", "123456");
            db.insertWithOnConflict("users_cache", null, e3, SQLiteDatabase.CONFLICT_REPLACE);

            // 4. Documents (Cours & TPs enrichis)
            String pdfDummy = "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf";

            ContentValues d1 = new ContentValues();
            d1.put("id", "doc_1");
            d1.put("titre", "Cours 1 - Jetpack Compose & UI Modernes");
            d1.put("type", "Cours");
            d1.put("matiere", "Développement Mobile");
            d1.put("filiere", "LSI1");
            d1.put("url", pdfDummy);
            d1.put("enseignant_id", "prof_1");
            d1.put("enseignant_nom", "Prof. Slim Amor");
            d1.put("date", now - 86400000L * 3);
            d1.put("description", "Introduction aux composants déclaratifs Android, State hoisting et Material 3.");
            d1.put("date_limite", "");
            db.insertWithOnConflict("documents_cache", null, d1, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues d2 = new ContentValues();
            d2.put("id", "doc_2");
            d2.put("titre", "TP 1 - Application Android avec SQLite & UI 3D");
            d2.put("type", "TP");
            d2.put("matiere", "Développement Mobile");
            d2.put("filiere", "LSI1");
            d2.put("url", pdfDummy);
            d2.put("enseignant_id", "prof_1");
            d2.put("enseignant_nom", "Prof. Slim Amor");
            d2.put("date", now - 86400000L * 2);
            d2.put("description", "Création de la base locale SQLite, implémentation des CRUD et composants Material Design.");
            d2.put("date_limite", "28/11/2026");
            db.insertWithOnConflict("documents_cache", null, d2, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues d3 = new ContentValues();
            d3.put("id", "doc_3");
            d3.put("titre", "Cours 2 - Modélisation & Data Processing");
            d3.put("type", "Cours");
            d3.put("matiere", "Analyse de Données");
            d3.put("filiere", "LSI1");
            d3.put("url", pdfDummy);
            d3.put("enseignant_id", "prof_2");
            d3.put("enseignant_nom", "Prof. Fatma Gharbi");
            d3.put("date", now - 86400000L * 4);
            d3.put("description", "Techniques d'exploration de données multidimensionnelles et nettoyage statistique.");
            d3.put("date_limite", "");
            db.insertWithOnConflict("documents_cache", null, d3, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues d4 = new ContentValues();
            d4.put("id", "doc_4");
            d4.put("titre", "TP 2 - Exploration de Data avec Pandas");
            d4.put("type", "TP");
            d4.put("matiere", "Analyse de Données");
            d4.put("filiere", "LSI1");
            d4.put("url", pdfDummy);
            d4.put("enseignant_id", "prof_2");
            d4.put("enseignant_nom", "Prof. Fatma Gharbi");
            d4.put("date", now - 86400000L * 1);
            d4.put("description", "Manipulation de DataFrames Pandas et visualisations Matplotlib.");
            d4.put("date_limite", "30/11/2026");
            db.insertWithOnConflict("documents_cache", null, d4, SQLiteDatabase.CONFLICT_REPLACE);

            // 5. Notes d'examen
            ContentValues n1 = new ContentValues();
            n1.put("id", "note_1");
            n1.put("etudiant_id", "etudiant_1");
            n1.put("etudiant_nom", "Mohamed Ben Ali");
            n1.put("matiere", "Développement Mobile");
            n1.put("filiere", "LSI1");
            n1.put("valeur", 16.5);
            n1.put("enseignant_id", "prof_1");
            n1.put("date", now - 3600000L * 5);
            db.insertWithOnConflict("notes_cache", null, n1, SQLiteDatabase.CONFLICT_REPLACE);

            // 6. Comptes Rendus (avec un noté et un en attente)
            ContentValues cr1 = new ContentValues();
            cr1.put("id", "cr_1");
            cr1.put("etudiant_id", "etudiant_1");
            cr1.put("etudiant_nom", "Mohamed Ben Ali");
            cr1.put("document_id", "doc_2");
            cr1.put("document_titre", "TP 1 - Application Android avec SQLite & UI 3D");
            cr1.put("url", pdfDummy);
            cr1.put("date", now - 3600000L * 10);
            cr1.put("note", 17.0);
            cr1.put("commentaire", "Excellent travail ! Code soigné, architecture MVC et base SQLite bien synchronisée.");
            cr1.put("statut", "NOTE");
            cr1.put("date_notation", now - 3600000L * 2);
            cr1.put("description_etudiant", "Projet complet avec gestion de base de données locale.");
            cr1.put("matiere", "Développement Mobile");
            cr1.put("filiere", "LSI1");
            db.insertWithOnConflict("comptes_rendus_cache", null, cr1, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues cr2 = new ContentValues();
            cr2.put("id", "cr_2");
            cr2.put("etudiant_id", "etudiant_2");
            cr2.put("etudiant_nom", "Sarra Trabelsi");
            cr2.put("document_id", "doc_4");
            cr2.put("document_titre", "TP 2 - Exploration de Data avec Pandas");
            cr2.put("url", pdfDummy);
            cr2.put("date", now - 3600000L * 6);
            cr2.put("note", -1.0);
            cr2.put("commentaire", "");
            cr2.put("statut", "EN_ATTENTE");
            cr2.put("date_notation", 0L);
            cr2.put("description_etudiant", "Notebook Jupyter et rapport d'analyse en format PDF.");
            cr2.put("matiere", "Analyse de Données");
            cr2.put("filiere", "LSI1");
            db.insertWithOnConflict("comptes_rendus_cache", null, cr2, SQLiteDatabase.CONFLICT_REPLACE);

            // 7. Messages
            ContentValues m1 = new ContentValues();
            m1.put("id", "msg_1");
            m1.put("expediteur_id", "prof_1");
            m1.put("expediteur_nom", "Prof. Slim Amor");
            m1.put("destinataire_id", "etudiant_1");
            m1.put("destinataire_nom", "Mohamed Ben Ali");
            m1.put("texte", "Bonjour Mohamed, j'ai bien reçu votre compte rendu. Très bonne réalisation.");
            m1.put("date", now - 3600000L * 3);
            db.insertWithOnConflict("messages_cache", null, m1, SQLiteDatabase.CONFLICT_REPLACE);

            // 8. Notifications initiales
            ContentValues notif1 = new ContentValues();
            notif1.put("id", "notif_1");
            notif1.put("titre", "TP Noté : Développement Mobile");
            notif1.put("message", "Prof. Slim Amor a évalué votre compte rendu du TP 1 : 17.00/20. Bravo !");
            notif1.put("type", "NOTE");
            notif1.put("date", now - 3600000L * 2);
            notif1.put("lu", 0);
            notif1.put("role_cible", "etudiant");
            notif1.put("user_id", "etudiant_1");
            db.insertWithOnConflict("notifications_cache", null, notif1, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues notif2 = new ContentValues();
            notif2.put("id", "notif_2");
            notif2.put("titre", "Nouveau TP Publié !");
            notif2.put("message", "Le TP \"TP 2 - Exploration de Data avec Pandas\" a été publié pour LSI1.");
            notif2.put("type", "TP");
            notif2.put("date", now - 86400000L * 1);
            notif2.put("lu", 0);
            notif2.put("role_cible", "etudiant");
            notif2.put("user_id", "all");
            db.insertWithOnConflict("notifications_cache", null, notif2, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues notif3 = new ContentValues();
            notif3.put("id", "notif_3");
            notif3.put("titre", "Nouveau Compte Rendu Remis");
            notif3.put("message", "Sarra Trabelsi a soumis son compte rendu pour \"TP 2 - Exploration de Data avec Pandas\".");
            notif3.put("type", "CR");
            notif3.put("date", now - 3600000L * 6);
            notif3.put("lu", 0);
            notif3.put("role_cible", "enseignant");
            notif3.put("user_id", "prof_2");
            db.insertWithOnConflict("notifications_cache", null, notif3, SQLiteDatabase.CONFLICT_REPLACE);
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
