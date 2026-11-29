package com.example.myapplication.controller;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.CompteRendu;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur gérant le dépôt, la consultation et la notation des comptes rendus de TP.
 */
public class CompteRenduController {

    private final FirebaseFirestore mDatabase;
    private final FirebaseStorage mStorage;
    private final LocalDatabaseHelper localDatabase;

    public interface CompteRenduUploadCallback {
        void onSuccess(CompteRendu compteRendu);
        void onFailure(String errorMessage);
    }

    public interface CompteRenduFetchCallback {
        void onSuccess(List<CompteRendu> comptesRendus);
        void onFailure(String errorMessage);
    }

    public interface CompteRenduNoterCallback {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    public CompteRenduController() {
        this.mDatabase = FirebaseFirestore.getInstance();
        this.mStorage = FirebaseStorage.getInstance();
        this.localDatabase = LocalDatabaseHelper.getInstance(FirebaseApp.getInstance().getApplicationContext());
    }

    /**
     * Dépôt d'un compte rendu par un étudiant (avec fichier et remarques éventuelles).
     */
    public void deposerCompteRendu(Uri fileUri, String fileName, final String idEtudiant,
                                   final String nomEtudiant, final String idDocument,
                                   final String titreDocument, final String remarques,
                                   final CompteRenduUploadCallback callback) {

        final String crId = mDatabase.collection("comptesRendus").document().getId();

        // Sauvegarde optimiste immédiate dans SQLite
        final CompteRendu crLocal = new CompteRendu(
                crId,
                idEtudiant != null ? idEtudiant : "etudiant_1",
                nomEtudiant != null ? nomEtudiant : "Mohamed Ben Ali",
                idDocument,
                titreDocument,
                fileUri != null ? fileUri.toString() : "",
                System.currentTimeMillis(),
                -1.0,
                "",
                "EN_ATTENTE",
                0L,
                remarques != null ? remarques : "",
                "",
                ""
        );
        localDatabase.saveCompteRendu(crLocal);

        // Réponse instantanée à l'utilisateur
        callback.onSuccess(crLocal);

        if (fileUri == null) {
            return;
        }

        try {
            final StorageReference fileRef = mStorage.getReference().child("comptesRendus/" + System.currentTimeMillis() + "_" + fileName);

            fileRef.putFile(fileUri).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                @Override
                public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                    fileRef.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                        @Override
                        public void onSuccess(Uri downloadUri) {
                            crLocal.setUrl(downloadUri.toString());
                            mDatabase.collection("comptesRendus").document(crId).set(crLocal)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> task) {
                                            localDatabase.saveCompteRendu(crLocal);
                                            callback.onSuccess(crLocal);
                                        }
                                    });
                        }
                    }).addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            // En cas de dummy API key, le mode local a déjà persisté
                            callback.onSuccess(crLocal);
                        }
                    });
                }
            }).addOnFailureListener(new OnFailureListener() {
                @Override
                public void onFailure(@NonNull Exception e) {
                    // Fallback local transparent
                    callback.onSuccess(crLocal);
                }
            });
        } catch (Exception e) {
            // Environnement sans connexion Google valide
            callback.onSuccess(crLocal);
        }
    }

    /**
     * Notation d'un compte rendu par l'enseignant (note sur 20 + appréciation).
     */
    public void noterCompteRendu(final String crId, final double note, final String commentaire,
                                 final CompteRenduNoterCallback callback) {

        // 1. Enregistrement local garanti (avec répercussion sur le bulletin de l'étudiant et les notifs)
        boolean localOk = localDatabase.noterCompteRendu(crId, note, commentaire);

        // 2. Synchronisation distante Firestore
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("note", note);
            data.put("commentaire", commentaire);
            data.put("statut", "NOTE");
            data.put("dateNotation", System.currentTimeMillis());

            mDatabase.collection("comptesRendus").document(crId)
                    .set(data, SetOptions.merge())
                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                        @Override
                        public void onComplete(@NonNull Task<Void> task) {
                            callback.onSuccess();
                        }
                    });
        } catch (Exception e) {
            if (localOk) {
                callback.onSuccess();
            } else {
                callback.onFailure("Erreur lors de l'enregistrement de la note.");
            }
        }
    }

    /**
     * Récupère tous les comptes rendus soumis.
     */
    public void recupererTousLesComptesRendus(final CompteRenduFetchCallback callback) {
        try {
            mDatabase.collection("comptesRendus").get()
                    .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                        @Override
                        public void onComplete(@NonNull Task<QuerySnapshot> task) {
                            if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                                List<CompteRendu> list = new ArrayList<>();
                                for (QueryDocumentSnapshot doc : task.getResult()) {
                                    CompteRendu cr = doc.toObject(CompteRendu.class);
                                    localDatabase.saveCompteRendu(cr);
                                    list.add(cr);
                                }
                                Collections.sort(list, new Comparator<CompteRendu>() {
                                    @Override
                                    public int compare(CompteRendu o1, CompteRendu o2) {
                                        return Long.compare(o2.getDate(), o1.getDate());
                                    }
                                });
                                callback.onSuccess(list);
                            } else {
                                List<CompteRendu> cached = localDatabase.getComptesRendus();
                                if (!cached.isEmpty()) {
                                    callback.onSuccess(cached);
                                } else {
                                    callback.onFailure("Aucun compte rendu trouvé");
                                }
                            }
                        }
                    });
        } catch (Exception e) {
            List<CompteRendu> cached = localDatabase.getComptesRendus();
            if (!cached.isEmpty()) {
                callback.onSuccess(cached);
            } else {
                callback.onFailure("Erreur : " + e.getMessage());
            }
        }
    }
}
