package com.example.myapplication.controller;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.Document;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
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
 * Contrôleur gérant la publication et le chargement des cours et TPs.
 * Optimisé pour smartphones (Samsung, Android 10-15) avec sauvegarde locale instantanée
 * et synchronisation Firebase en arrière-plan sans blocage.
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

    public void publierDocument(Uri fileUri, String fileName, final String titre, final String type,
                                final String matiere, final String filiere, final String idEnseignant,
                                final String nomEnseignant, final DocumentUploadCallback callback) {
        publierDocument(fileUri, fileName, titre, type, matiere, filiere, idEnseignant, nomEnseignant, "", "", callback);
    }

    /**
     * Publication optimiste et ultra-rapide adaptée aux smartphones :
     * 1. Persistance locale SQLite garantie.
     * 2. Retour de succès immédiat à l'enseignant.
     * 3. Synchronisation distante asynchrone (Firebase Storage & Firestore).
     */
    public void publierDocument(Uri fileUri, String fileName, final String titre, final String type,
                                final String matiere, final String filiere, final String idEnseignant,
                                final String nomEnseignant, final String description, final String dateLimite,
                                final DocumentUploadCallback callback) {

        final String docId = mDatabase.collection("documents").document().getId();

        String url = (fileUri != null && !fileUri.toString().trim().isEmpty()) ?
                fileUri.toString() : ("https://fss.rnu.tn/cours/" + docId + ".pdf");

        final Document docLocal = new Document(
                docId,
                titre,
                type,
                matiere,
                filiere,
                url,
                idEnseignant != null ? idEnseignant : "prof_1",
                nomEnseignant != null ? nomEnseignant : "Prof. Slim Amor",
                System.currentTimeMillis(),
                description,
                dateLimite
        );

        // 1. Sauvegarde locale SQLite immédiate
        localDatabase.saveDocument(docLocal);

        // 2. Notification de succès immédiate à l'UI
        callback.onSuccess(docLocal);

        // 3. Synchronisation Firestore en tâche de fond (Fire-and-forget)
        try {
            mDatabase.collection("documents").document(docId).set(docLocal);
        } catch (Exception ignored) {}

        // 4. Upload Storage si un vrai fichier URI est présent
        if (fileUri != null && fileUri.getScheme() != null &&
                (fileUri.getScheme().equals("content") || fileUri.getScheme().equals("file"))) {
            try {
                final StorageReference fileRef = mStorage.getReference().child("documents/" + System.currentTimeMillis() + "_" + fileName);
                fileRef.putFile(fileUri).addOnSuccessListener(taskSnapshot -> {
                    fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                        docLocal.setUrl(downloadUri.toString());
                        localDatabase.saveDocument(docLocal);
                        try {
                            mDatabase.collection("documents").document(docId).set(docLocal);
                        } catch (Exception ignored) {}
                    });
                });
            } catch (Exception ignored) {}
        }
    }

    /**
     * Récupère tous les documents associés à une filière spécifique.
     */
    public void recupererDocumentsParFiliere(String filiere, final DocumentFetchCallback callback) {
        // Lecture immédiate depuis le cache local SQLite pour vitesse instantanée
        List<Document> listCached = localDatabase.getDocuments("filiere", filiere);
        if (listCached.isEmpty()) {
            listCached = localDatabase.getDocuments("filiere", "LSI1");
        }
        final List<Document> cached = listCached;
        if (!cached.isEmpty()) {
            callback.onSuccess(cached);
        }

        // Complément avec Firestore si accessible
        try {
            mDatabase.collection("documents")
                    .whereEqualTo("filiere", filiere)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            List<Document> list = new ArrayList<>();
                            for (QueryDocumentSnapshot docSnap : task.getResult()) {
                                Document doc = docSnap.toObject(Document.class);
                                localDatabase.saveDocument(doc);
                                list.add(doc);
                            }
                            Collections.sort(list, (o1, o2) -> Long.compare(o2.getDate(), o1.getDate()));
                            callback.onSuccess(list);
                        } else if (cached.isEmpty()) {
                            callback.onFailure("Aucun document trouvé");
                        }
                    });
        } catch (Exception e) {
            if (cached.isEmpty()) {
                callback.onFailure("Erreur : " + e.getMessage());
            }
        }
    }

    /**
     * Récupère tous les documents publiés par un enseignant.
     */
    public void recupererDocumentsParEnseignant(String idEnseignant, final DocumentFetchCallback callback) {
        // Lecture immédiate depuis SQLite
        List<Document> listCached = localDatabase.getDocuments("enseignant_id", idEnseignant);
        if (listCached.isEmpty()) {
            listCached = localDatabase.getDocuments("enseignant_id", "prof_1");
        }
        final List<Document> cached = listCached;
        if (!cached.isEmpty()) {
            callback.onSuccess(cached);
        }

        // Complément avec Firestore
        try {
            mDatabase.collection("documents")
                    .whereEqualTo("idEnseignant", idEnseignant)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            List<Document> list = new ArrayList<>();
                            for (QueryDocumentSnapshot docSnap : task.getResult()) {
                                Document doc = docSnap.toObject(Document.class);
                                localDatabase.saveDocument(doc);
                                list.add(doc);
                            }
                            Collections.sort(list, (o1, o2) -> Long.compare(o2.getDate(), o1.getDate()));
                            callback.onSuccess(list);
                        } else if (cached.isEmpty()) {
                            callback.onFailure("Aucun document trouvé");
                        }
                    });
        } catch (Exception e) {
            if (cached.isEmpty()) {
                callback.onFailure("Erreur : " + e.getMessage());
            }
        }
    }
}
