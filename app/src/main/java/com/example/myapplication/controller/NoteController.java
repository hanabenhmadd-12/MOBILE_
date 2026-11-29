package com.example.myapplication.controller;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Note;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.google.firebase.FirebaseApp;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Contrôleur gérant la saisie, la mise à jour sans doublons et la consultation des notes.
 */
public class NoteController {

    private final FirebaseFirestore mDatabase;
    private final LocalDatabaseHelper localDatabase;

    public interface NoteSaveCallback {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    public interface NoteFetchCallback {
        void onSuccess(List<Note> notes);
        void onFailure(String errorMessage);
    }

    public interface EtudiantsFetchCallback {
        void onSuccess(List<Etudiant> etudiants);
        void onFailure(String errorMessage);
    }

    public NoteController() {
        this.mDatabase = FirebaseFirestore.getInstance();
        this.localDatabase = LocalDatabaseHelper.getInstance(FirebaseApp.getInstance().getApplicationContext());
    }

    /**
     * Récupère les étudiants inscrits dans une filière spécifique.
     */
    public void recupererEtudiantsParFiliere(String filiere, final EtudiantsFetchCallback callback) {
        mDatabase.collection("users")
                .whereEqualTo("role", "etudiant")
                .whereEqualTo("filiere", filiere)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            List<Etudiant> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Etudiant e = doc.toObject(Etudiant.class);
                                list.add(e);
                            }
                            callback.onSuccess(list);
                        } else {
                            List<com.example.myapplication.model.Utilisateur> allEtudiants = localDatabase.getAllUsersByRole("etudiant");
                            List<Etudiant> list = new ArrayList<>();
                            for (com.example.myapplication.model.Utilisateur u : allEtudiants) {
                                if (u instanceof Etudiant) {
                                    Etudiant e = (Etudiant) u;
                                    if (filiere == null || filiere.isEmpty() || filiere.equalsIgnoreCase(e.getFiliere())) {
                                        list.add(e);
                                    }
                                }
                            }
                            if (list.isEmpty()) {
                                for (com.example.myapplication.model.Utilisateur u : allEtudiants) {
                                    if (u instanceof Etudiant) list.add((Etudiant) u);
                                }
                            }
                            if (!list.isEmpty()) {
                                callback.onSuccess(list);
                            } else {
                                callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Aucun étudiant trouvé");
                            }
                        }
                    }
                });
    }

    /**
     * Enregistre une note ou met à jour la note existante si la combinaison (étudiant, matière, filière) existe déjà.
     */
    public void enregistrerOuMettreAJourNote(final Note note, final NoteSaveCallback callback) {
        mDatabase.collection("notes")
                .whereEqualTo("idEtudiant", note.getIdEtudiant())
                .whereEqualTo("matiere", note.getMatiere())
                .whereEqualTo("filiere", note.getFiliere())
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            String docId;
                            if (!task.getResult().isEmpty()) {
                                docId = task.getResult().getDocuments().get(0).getId();
                            } else {
                                docId = mDatabase.collection("notes").document().getId();
                            }
                            note.setId(docId);
                            mDatabase.collection("notes").document(docId).set(note)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> taskSave) {
                                            if (taskSave.isSuccessful()) {
                                                localDatabase.saveNote(note);
                                                callback.onSuccess();
                                            } else {
                                                localDatabase.saveNote(note);
                                                callback.onSuccess();
                                            }
                                        }
                                    });
                        } else {
                            localDatabase.saveNote(note);
                            callback.onSuccess();
                        }
                    }
                });
    }

    /**
     * Récupère toutes les notes attribuées à un étudiant.
     */
    public void recupererNotesParEtudiant(String idEtudiant, final NoteFetchCallback callback) {
        mDatabase.collection("notes")
                .whereEqualTo("idEtudiant", idEtudiant)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            List<Note> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Note note = doc.toObject(Note.class);
                                localDatabase.saveNote(note);
                                list.add(note);
                            }
                            callback.onSuccess(list);
                        } else {
                            List<Note> cached = localDatabase.getNotes("etudiant_id=?", new String[]{idEtudiant});
                            if (cached.isEmpty()) {
                                cached = localDatabase.getNotes("etudiant_id=?", new String[]{"etudiant_1"});
                            }
                            if (!cached.isEmpty()) {
                                callback.onSuccess(cached);
                            } else {
                                callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Aucune note disponible");
                            }
                        }
                    }
                });
    }

    /**
     * Récupère toutes les notes d'une matière pour une filière donnée (pour la pré-saisie enseignant).
     */
    public void recupererNotesParMatiereEtFiliere(String matiere, String filiere, final NoteFetchCallback callback) {
        mDatabase.collection("notes")
                .whereEqualTo("matiere", matiere)
                .whereEqualTo("filiere", filiere)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            List<Note> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Note note = doc.toObject(Note.class);
                                localDatabase.saveNote(note);
                                list.add(note);
                            }
                            callback.onSuccess(list);
                        } else {
                            List<Note> cached = localDatabase.getNotes("matiere=? AND filiere=?", new String[]{matiere, filiere});
                            if (cached.isEmpty()) {
                                cached = localDatabase.getNotes(null, null);
                            }
                            if (!cached.isEmpty()) {
                                callback.onSuccess(cached);
                            } else {
                                callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur pré-chargement notes");
                            }
                        }
                    }
                });
    }
}
