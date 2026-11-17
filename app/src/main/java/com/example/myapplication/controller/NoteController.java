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
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Etudiant> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Etudiant e = doc.toObject(Etudiant.class);
                                list.add(e);
                            }
                            callback.onSuccess(list);
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur chargement étudiants";
                            callback.onFailure(err);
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
                                // Note existante -> Mise à jour
                                docId = task.getResult().getDocuments().get(0).getId();
                            } else {
                                // Nouvelle note -> Création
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
                                                String err = taskSave.getException() != null ? taskSave.getException().getMessage() : "Erreur enregistrement";
                                                callback.onFailure(err);
                                            }
                                        }
                                    });
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur vérification doublon";
                            callback.onFailure(err);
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
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Note> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Note note = doc.toObject(Note.class);
                                localDatabase.saveNote(note);
                                list.add(note);
                            }
                            callback.onSuccess(list);
                        } else {
                            List<Note> cached = localDatabase.getNotes("etudiant_id=?", new String[]{idEtudiant});
                            if (!cached.isEmpty()) callback.onSuccess(cached); else callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur chargement notes");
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
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Note> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Note note = doc.toObject(Note.class);
                                localDatabase.saveNote(note);
                                list.add(note);
                            }
                            callback.onSuccess(list);
                        } else {
                            List<Note> cached = localDatabase.getNotes("matiere=? AND filiere=?", new String[]{matiere, filiere});
                            if (!cached.isEmpty()) callback.onSuccess(cached); else callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur pré-chargement notes");
                        }
                    }
                });
    }
}
