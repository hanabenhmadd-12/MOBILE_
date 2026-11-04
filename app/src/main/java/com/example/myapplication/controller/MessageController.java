package com.example.myapplication.controller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Message;
import com.example.myapplication.model.Utilisateur;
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
import java.util.List;

/**
 * Contrôleur gérant l'envoi, la réception en temps réel (addSnapshotListener) et les contacts pour la messagerie.
 */
public class MessageController {

    private final FirebaseFirestore mDatabase;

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
    }

    /**
     * Envoie un message dans Cloud Firestore.
     */
    public void envoyerMessage(Message message, final MessageSendCallback callback) {
        String msgId = mDatabase.collection("messages").document().getId();
        message.setId(msgId);

        mDatabase.collection("messages").document(msgId).set(message)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            callback.onSuccess();
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur envoi message";
                            callback.onFailure(err);
                        }
                    }
                });
    }

    /**
     * Écoute en temps réel (SnapshotListener) tous les messages échangés entre deux utilisateurs.
     */
    public ListenerRegistration ecouterMessagesTempsReel(final String userId1, final String userId2, final MessageListenerCallback callback) {
        return mDatabase.collection("messages")
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (error != null) {
                            callback.onError(error.getMessage());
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
                                        filteredList.add(msg);
                                    }
                                }
                            }
                            // Tri chronologique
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
     * Récupère la liste des interlocuteurs possibles (Enseignants pour un Étudiant, ou Étudiants pour un Enseignant).
     */
    public void recupererContacts(String currentRole, final ContactsFetchCallback callback) {
        String targetRole = "etudiant".equals(currentRole) ? "enseignant" : "etudiant";

        mDatabase.collection("users")
                .whereEqualTo("role", targetRole)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Utilisateur> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : task.getResult()) {
                                Utilisateur u = doc.toObject(Utilisateur.class);
                                list.add(u);
                            }
                            callback.onSuccess(list);
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Erreur chargement contacts";
                            callback.onFailure(err);
                        }
                    }
                });
    }
}