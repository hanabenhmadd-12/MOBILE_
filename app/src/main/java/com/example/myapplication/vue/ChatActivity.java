package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.MessageController;
import com.example.myapplication.model.Message;
import com.example.myapplication.vue.adapters.MessageAdapter;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité de discussion en temps réel (SnapshotListener) entre deux utilisateurs.
 */
public class ChatActivity extends AppCompatActivity {

    private TextView tvChatDestinataire;
    private ProgressBar progressBarChat;
    private TextView tvEmptyChat;
    private RecyclerView rvChatMessages;
    private EditText etMessageInput;
    private Button btnEnvoyerMessage;

    private MessageController messageController;
    private MessageAdapter messageAdapter;
    private List<Message> messageList;
    private ListenerRegistration listenerRegistration;

    private String currentUserId;
    private String currentUserName;
    private String destinataireId;
    private String destinataireNom;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        messageController = new MessageController();
        messageList = new ArrayList<>();

        recupererIntentData();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        ecouterMessages();
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            currentUserId = intent.getStringExtra("current_user_id");
            currentUserName = intent.getStringExtra("current_user_nom");
            destinataireId = intent.getStringExtra("destinataire_id");
            destinataireNom = intent.getStringExtra("destinataire_nom");
        }
        if (currentUserId == null && com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
    }

    private void init() {
        tvChatDestinataire = findViewById(R.id.tvChatDestinataire);
        progressBarChat = findViewById(R.id.progressBarChat);
        tvEmptyChat = findViewById(R.id.tvEmptyChat);
        rvChatMessages = findViewById(R.id.rvChatMessages);
        etMessageInput = findViewById(R.id.etMessageInput);
        btnEnvoyerMessage = findViewById(R.id.btnEnvoyerMessage);

        if (destinataireNom != null) {
            tvChatDestinataire.setText(destinataireNom);
        }

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvChatMessages.setLayoutManager(layoutManager);

        messageAdapter = new MessageAdapter(messageList, currentUserId);
        rvChatMessages.setAdapter(messageAdapter);

        btnEnvoyerMessage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnEnvoyerMessage);
                envoyerMessage();
            }
        });
    }

    private void ecouterMessages() {
        if (currentUserId == null || destinataireId == null) return;

        showLoading(true);
        listenerRegistration = messageController.ecouterMessagesTempsReel(currentUserId, destinataireId, new MessageController.MessageListenerCallback() {
            @Override
            public void onMessagesUpdated(List<Message> messages) {
                showLoading(false);
                messageList.clear();
                messageList.addAll(messages);
                messageAdapter.notifyDataSetChanged();
                if (!messageList.isEmpty()) {
                    rvChatMessages.scrollToPosition(messageList.size() - 1);
                }
                updateEmptyView();
            }

            @Override
            public void onError(String errorMessage) {
                showLoading(false);
                Toast.makeText(ChatActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void envoyerMessage() {
        String texte = etMessageInput.getText().toString().trim();
        if (texte.isEmpty()) {
            return;
        }

        Message message = new Message("msg_" + System.currentTimeMillis(), currentUserId, currentUserName, destinataireId, destinataireNom, texte, System.currentTimeMillis());

        etMessageInput.setText("");
        // Sauvegarde immédiate dans le cache SQLite pour fluidité instantanée
        com.example.myapplication.data.LocalDatabaseHelper.getInstance(this).saveMessage(message);
        com.example.myapplication.util.NotificationHelper.notifyMessageEnvoye(this, destinataireNom != null ? destinataireNom : "Interlocuteur", texte);

        messageController.envoyerMessage(message, new MessageController.MessageSendCallback() {
            @Override
            public void onSuccess() {
                // Message envoyé avec succès sur Firebase
            }

            @Override
            public void onFailure(String errorMessage) {
                // Enregistrement local déjà effectué
            }
        });
    }

    private void updateEmptyView() {
        if (messageList.isEmpty()) {
            tvEmptyChat.setVisibility(View.VISIBLE);
            rvChatMessages.setVisibility(View.GONE);
        } else {
            tvEmptyChat.setVisibility(View.GONE);
            rvChatMessages.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarChat.setVisibility(View.VISIBLE);
            rvChatMessages.setVisibility(View.GONE);
            tvEmptyChat.setVisibility(View.GONE);
        } else {
            progressBarChat.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}