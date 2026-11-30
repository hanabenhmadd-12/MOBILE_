package com.example.myapplication.controller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Message;
import com.example.myapplication.model.Utilisateur;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.google.firebase.FirebaseApp;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Contrôleur gérant l'envoi, la réception en temps réel et la récupération détaillée des contacts (Enseignants et Étudiants).
 */
public class MessageController {

    private final FirebaseFirestore mDatabase;
    private final LocalDatabaseHelper localDatabase;

    public interface MessageSendCallback {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    public interface MessageListenerCallback {
        void onMessagesUpdated(List<Message> messages);
        void onError(String errorMessage);
    }

    public interface ContactsFetchCallback {
        void onSuccess(List<Utilisateur> contacts);
        void onFailure(String errorMessage);
    }

    public MessageController() {
        this.mDatabase = FirebaseFirestore.getInstance();
        this.localDatabase = LocalDatabaseHelper.getInstance(FirebaseApp.getInstance().getApplicationContext());
    }

    public void envoyerMessage(Message message, final MessageSendCallback callback) {
        String msgId = mDatabase.collection("messages").document().getId();
        message.setId(msgId);

        mDatabase.collection("messages").document(msgId).set(message)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            localDatabase.saveMessage(message);
                            callback.onSuccess();
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur envoi message";
                            callback.onFailure(err);
                        }
                    }
                });
    }

    public ListenerRegistration ecouterMessagesTempsReel(final String userId1, final String userId2, final MessageListenerCallback callback) {
        // Seuls les messages où l'utilisateur est expéditeur ou destinataire sont téléchargés
        return mDatabase.collection("messages")
                .where(com.google.firebase.firestore.Filter.or(
                        com.google.firebase.firestore.Filter.equalTo("idExpediteur", userId1),
                        com.google.firebase.firestore.Filter.equalTo("idDestinataire", userId1)))
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (error != null) {
                            List<Message> cached = localDatabase.getMessages(userId1, userId2);
                            if (!cached.isEmpty()) callback.onMessagesUpdated(cached); else callback.onError(error.getMessage());
                            return;
                        }

                        if (value != null) {
                            List<Message> filteredList = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : value) {
                                Message msg = doc.toObject(Message.class);
                                if (msg != null && msg.getIdExpediteur() != null && msg.getIdDestinataire() != null) {
                                    boolean option1 = msg.getIdExpediteur().equals(userId1) && msg.getIdDestinataire().equals(userId2);
                                    boolean option2 = msg.getIdExpediteur().equals(userId2) && msg.getIdDestinataire().equals(userId1);
                                    if (option1 || option2) {
                                        localDatabase.saveMessage(msg);
                                        filteredList.add(msg);
                                    }
                                }
                            }
                            Collections.sort(filteredList, new Comparator<Message>() {
                                @Override
                                public int compare(Message m1, Message m2) {
                                    return Long.compare(m1.getDate(), m2.getDate());
                                }
                            });
                            callback.onMessagesUpdated(filteredList);
                        }
                    }
                });
    }

    /**
     * Récupère la liste complète des contacts (avec coordonnées, filières et matières)
     * depuis la base locale SQLite et Cloud Firestore.
     */
    public void recupererContacts(String currentRole, final ContactsFetchCallback callback) {
        final String targetRole = "etudiant".equals(currentRole) ? "enseignant" : "etudiant";
        final Set<String> uids = new HashSet<>();
        final List<Utilisateur> contactsList = new ArrayList<>();

        // 1. Charger depuis la base locale SQLite pour affichage immédiat
        List<Utilisateur> localList = localDatabase.getAllUsersByRole(targetRole);
        for (Utilisateur u : localList) {
            if (uids.add(u.getUid())) {
                contactsList.add(u);
            }
        }

        // 2. Synchroniser avec Cloud Firestore
        mDatabase.collection("users")
                .whereEqualTo("role", targetRole)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Utilisateur u;
                                if ("enseignant".equals(targetRole)) {
                                    u = doc.toObject(Enseignant.class);
                                } else {
                                    u = doc.toObject(Etudiant.class);
                                }
                                if (u != null) {
                                    if (uids.add(u.getUid())) {
                                        contactsList.add(u);
                                    } else {
                                        // Mettre à jour l'élément existant
                                        for (int i = 0; i < contactsList.size(); i++) {
                                            if (contactsList.get(i).getUid().equals(u.getUid())) {
                                                contactsList.set(i, u);
                                                break;
                                            }
                                        }
                                    }
                                    localDatabase.saveLocalUser(u, "");
                                }
                            }
                            callback.onSuccess(contactsList);
                        } else {
                            if (!contactsList.isEmpty()) {
                                callback.onSuccess(contactsList);
                            } else {
                                String err = task.getException() != null ? task.getException().getMessage() : "Erreur chargement contacts";
                                callback.onFailure(err);
                            }
                        }
                    }
                });
    }
}
