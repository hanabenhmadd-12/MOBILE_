package com.example.myapplication.controller;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Document;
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
 * Contrôleur gérant la publication et le chargement des cours et TPs via Firebase Storage & Firestore.
 */
public class DocumentController {

    private final FirebaseFirestore mDatabase;
    private final FirebaseStorage mStorage;
    private final LocalDatabaseHelper localDatabase;

    public interface DocumentUploadCallback {
        void onSuccess(Document document);
        void onFailure(String errorMessage);
    }

    public interface DocumentFetchCallback {
        void onSuccess(List<Document> documents);
        void onFailure(String errorMessage);
    }

    public DocumentController() {
        this.mDatabase = FirebaseFirestore.getInstance();
        this.mStorage = FirebaseStorage.getInstance();
        this.localDatabase = LocalDatabaseHelper.getInstance(FirebaseApp.getInstance().getApplicationContext());
    }

    /**
     * Uploade le fichier sur Firebase Storage puis enregistre les métadonnées du document dans Cloud Firestore.
     */
    public void publierDocument(Uri fileUri, String fileName, final String titre, final String type,
                                final String matiere, final String filiere, final String idEnseignant,
                                final String nomEnseignant, final DocumentUploadCallback callback) {

        final String docId = mDatabase.collection("documents").document().getId();
        final StorageReference fileRef = mStorage.getReference().child("documents/" + System.currentTimeMillis() + "_" + fileName);

        fileRef.putFile(fileUri).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
            @Override
            public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                fileRef.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                    @Override
                    public void onSuccess(Uri downloadUri) {
                        Document doc = new Document(docId, titre, type, matiere, filiere,
                                downloadUri.toString(), idEnseignant, nomEnseignant, System.currentTimeMillis());

                        mDatabase.collection("documents").document(docId).set(doc)
                                .addOnCompleteListener(new OnCompleteListener<Void>() {
                                    @Override
                                    public void onComplete(@NonNull Task<Void> task) {
                                        if (task.isSuccessful()) {
                                            localDatabase.saveDocument(doc);
                                            callback.onSuccess(doc);
                                        } else {
                                            String error = task.getException() != null ? task.getException().getMessage() : "Erreur Firestore";
                                            callback.onFailure(error);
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
                callback.onFailure("Échec de l'envoi du fichier : " + e.getMessage());
            }
        });
    }

    /**
     * Récupère tous les documents associés à une filière spécifique.
     */
    public void recupererDocumentsParFiliere(String filiere, final DocumentFetchCallback callback) {
        mDatabase.collection("documents")
                .whereEqualTo("filiere", filiere)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Document> list = new ArrayList<>();
                            for (QueryDocumentSnapshot docSnap : task.getResult()) {
                                Document doc = docSnap.toObject(Document.class);
                                localDatabase.saveDocument(doc);
                                list.add(doc);
                            }
                            // Trier par date décroissante
                            Collections.sort(list, new Comparator<Document>() {
                                @Override
                                public int compare(Document o1, Document o2) {
                                    return Long.compare(o2.getDate(), o1.getDate());
                                }
                            });
                            callback.onSuccess(list);
                        } else {
                            List<Document> cached = localDatabase.getDocuments("filiere", filiere);
                            if (!cached.isEmpty()) callback.onSuccess(cached); else callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur Firestore");
                        }
                    }
                });
    }

    /**
     * Récupère tous les documents publiés par un enseignant.
     */
    public void recupererDocumentsParEnseignant(String idEnseignant, final DocumentFetchCallback callback) {
        mDatabase.collection("documents")
                .whereEqualTo("idEnseignant", idEnseignant)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Document> list = new ArrayList<>();
                            for (QueryDocumentSnapshot docSnap : task.getResult()) {
                                Document doc = docSnap.toObject(Document.class);
                                localDatabase.saveDocument(doc);
                                list.add(doc);
                            }
                            Collections.sort(list, new Comparator<Document>() {
                                @Override
                                public int compare(Document o1, Document o2) {
                                    return Long.compare(o2.getDate(), o1.getDate());
                                }
                            });
                            callback.onSuccess(list);
                        } else {
                            List<Document> cached = localDatabase.getDocuments("enseignant_id", idEnseignant);
                            if (!cached.isEmpty()) callback.onSuccess(cached); else callback.onFailure(task.getException() != null ? task.getException().getMessage() : "Erreur Firestore");
                        }
                    }
                });
    }
}
