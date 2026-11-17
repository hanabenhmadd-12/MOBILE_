package com.example.myapplication.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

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

/** Cache SQLite local des données synchronisées depuis Firebase et gestion du mode hors-ligne. */
public final class LocalDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "uniconnect_cache.db";
    private static final int DATABASE_VERSION = 2;
    private static LocalDatabaseHelper instance;

    public static synchronized LocalDatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new LocalDatabaseHelper(context.getApplicationContext());
        return instance;
    }

    private LocalDatabaseHelper(Context context) { super(context, DATABASE_NAME, null, DATABASE_VERSION); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
    }

    private void createTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS documents_cache (id TEXT PRIMARY KEY, titre TEXT, type TEXT, matiere TEXT, filiere TEXT, url TEXT, enseignant_id TEXT, enseignant_nom TEXT, date INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS notes_cache (id TEXT PRIMARY KEY, etudiant_id TEXT, etudiant_nom TEXT, matiere TEXT, filiere TEXT, valeur REAL, enseignant_id TEXT, date INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS comptes_rendus_cache (id TEXT PRIMARY KEY, etudiant_id TEXT, etudiant_nom TEXT, document_id TEXT, document_titre TEXT, url TEXT, date INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS messages_cache (id TEXT PRIMARY KEY, expediteur_id TEXT, expediteur_nom TEXT, destinataire_id TEXT, destinataire_nom TEXT, texte TEXT, date INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS matieres_cache (nom TEXT PRIMARY KEY, date INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS users_cache (uid TEXT PRIMARY KEY, nom TEXT, email TEXT, role TEXT, filiere TEXT, filieres TEXT, matieres TEXT, password TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        createTables(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        createTables(db);
    }

    /* ================= GESTION DES MATIERES EN BASE DE DONNEES ================= */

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

    /* ================= GESTION DES UTILISATEURS EN BASE DE DONNEES ================= */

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

    /* ================= CACHE CLASSIQUE ================= */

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
        getWritableDatabase().insertWithOnConflict("documents_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Document> getDocuments(String column, String value) {
        List<Document> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("documents_cache", null, column + "=?", new String[]{value}, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                result.add(new Document(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getString(7), c.getLong(8)));
            }
            c.close();
        }
        return result;
    }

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

    public void saveCompteRendu(CompteRendu cr) {
        ContentValues v = new ContentValues();
        v.put("id", cr.getId());
        v.put("etudiant_id", cr.getIdEtudiant());
        v.put("etudiant_nom", cr.getNomEtudiant());
        v.put("document_id", cr.getIdDocument());
        v.put("document_titre", cr.getTitreDocument());
        v.put("url", cr.getUrl());
        v.put("date", cr.getDate());
        getWritableDatabase().insertWithOnConflict("comptes_rendus_cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<CompteRendu> getComptesRendus() {
        List<CompteRendu> result = new ArrayList<>();
        Cursor c = getReadableDatabase().query("comptes_rendus_cache", null, null, null, null, null, "date DESC");
        if (c != null) {
            while (c.moveToNext()) {
                result.add(new CompteRendu(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getLong(6)));
            }
            c.close();
        }
        return result;
    }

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
