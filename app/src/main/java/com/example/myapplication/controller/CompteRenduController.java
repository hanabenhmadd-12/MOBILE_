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
                idEtudiant,
                nomEtudiant != null ? nomEtudiant : "",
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

        // Le document est écrit dans Firestore immédiatement (sans attendre Storage),
        // le lien du fichier est ajouté ensuite dès que l'envoi est terminé.
        final Map<String, Object> meta = new HashMap<>();
        meta.put("id", crId);
        meta.put("idEtudiant", idEtudiant);
        meta.put("nomEtudiant", crLocal.getNomEtudiant());
        meta.put("idDocument", idDocument);
        meta.put("titreDocument", titreDocument);
        meta.put("url", "");
        meta.put("date", crLocal.getDate());
        meta.put("note", -1.0);
        meta.put("commentaire", "");
        meta.put("statut", "EN_ATTENTE");
        meta.put("dateNotation", 0L);
        meta.put("descriptionEtudiant", crLocal.getDescriptionEtudiant());
        meta.put("matiere", crLocal.getMatiere());
        meta.put("filiere", crLocal.getFiliere());

        mDatabase.collection("comptesRendus").document(crId).set(meta)
                .addOnSuccessListener(v -> {
                    callback.onSuccess(crLocal);
                    if (fileUri != null) {
                        envoyerFichier(fileUri, fileName, crId, crLocal);
                    }
                })
                .addOnFailureListener(e -> {
                    // Hors ligne : Firestore met l'écriture en file d'attente, la copie locale reste valable
                    callback.onSuccess(crLocal);
                });
    }

    private void envoyerFichier(Uri fileUri, String fileName, final String crId, final CompteRendu crLocal) {
        try {
            final StorageReference fileRef = mStorage.getReference()
                    .child("comptesRendus/" + crId + "_" + fileName);
            fileRef.putFile(fileUri)
                    .addOnSuccessListener(snap -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        crLocal.setUrl(uri.toString());
                        localDatabase.saveCompteRendu(crLocal);
                        Map<String, Object> upd = new HashMap<>();
                        upd.put("url", uri.toString());
                        mDatabase.collection("comptesRendus").document(crId).set(upd, SetOptions.merge());
                    }));
        } catch (Exception ignored) {
            // Storage indisponible : le compte rendu reste enregistré sans pièce jointe distante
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
                            if (!task.isSuccessful()) {
                                android.util.Log.w("CompteRenduCtrl", "Lecture Firestore échouée", task.getException());
                            }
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
