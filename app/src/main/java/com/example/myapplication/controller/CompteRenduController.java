package com.example.myapplication.controller;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.myapplication.model.CompteRendu;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.google.firebase.FirebaseApp;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Contrôleur gérant le dépôt et la consultation des comptes rendus de TP.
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

    public CompteRenduController() {
        this.mDatabase = FirebaseFirestore.getInstance();
        this.mStorage = FirebaseStorage.getInstance();
        this.localDatabase = LocalDatabaseHelper.getInstance(FirebaseApp.getInstance().getApplicationContext());
    }

    /**
     * Uploade le fichier du compte rendu sur Firebase Storage et enregistre le document dans Firestore.
     */
    public void deposerCompteRendu(Uri fileUri, String fileName, final String idEtudiant,
                                   final String nomEtudiant, final String idDocument,
                                   final String titreDocument, final CompteRenduUploadCallback callback) {

        final String crId = mDatabase.collection("comptesRendus").document().getId();
        final StorageReference fileRef = mStorage.getReference().child("comptesRendus/" + System.currentTimeMillis() + "_" + fileName);

        fileRef.putFile(fileUri).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
            @Override
            public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                fileRef.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                    @Override
                    public void onSuccess(Uri downloadUri) {
                        CompteRendu cr = new CompteRendu(crId, idEtudiant, nomEtudiant, idDocument, titreDocument,
                                downloadUri.toString(), System.currentTimeMillis());

                        mDatabase.collection("comptesRendus").document(crId).set(cr)
                                .addOnCompleteListener(new OnCompleteListener<Void>() {
                                    @Override
                                    public void onComplete(@NonNull Task<Void> task) {
                                        if (task.isSuccessful()) {
                                            localDatabase.saveCompteRendu(cr);
                                            callback.onSuccess(cr);
                                        } else {
                                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur Firestore";
                                            callback.onFailure(err);
                                        }
                                    }
                                });
                    }
                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        callback.onFailure("Erreur d'obtention de l'URL : " + e.getMessage());
                    }
                });
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                callback.onFailure("Échec de l'envoi du compte rendu : " + e.getMessage());
            }
        });
    }

    /**
     * Récupère tous les comptes rendus soumis par les étudiants.
     */
    public void recupererTousLesComptesRendus(final CompteRenduFetchCallback callback) {
        mDatabase.collection("comptesRendus").get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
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
                            if (!cached.isEmpty()) callback.onSuccess(cached); else callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur chargement des comptes rendus");
                        }
                    }
                });
    }
}
