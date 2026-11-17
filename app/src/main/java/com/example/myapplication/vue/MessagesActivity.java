package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.controller.MessageController;
import com.example.myapplication.model.Utilisateur;
import com.example.myapplication.vue.adapters.ContactAdapter;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité affichant la liste des profils avec recherche instantanée
 * (par nom, matière ou filière) pour envoyer des messages entre étudiants et professeurs.
 */
public class MessagesActivity extends AppCompatActivity {

    private TextInputLayout tilSearchContact;
    private EditText etSearchContact;
    private ProgressBar progressBarContacts;
    private TextView tvEmptyContacts;
    private RecyclerView rvContacts;

    private MessageController messageController;
    private AuthController authController;
    private ContactAdapter contactAdapter;
    private final List<Utilisateur> contactsList = new ArrayList<>();

    private String currentUserId;
    private String currentUserName;
    private String currentUserRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messages);

        messageController = new MessageController();
        authController = new AuthController();

        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerInfosUtilisateurEtContacts();
    }

    private void init() {
        tilSearchContact = findViewById(R.id.tilSearchContact);
        etSearchContact = findViewById(R.id.etSearchContact);
        progressBarContacts = findViewById(R.id.progressBarContacts);
        tvEmptyContacts = findViewById(R.id.tvEmptyContacts);
        rvContacts = findViewById(R.id.rvContacts);

        rvContacts.setLayoutManager(new LinearLayoutManager(this));
        contactAdapter = new ContactAdapter(contactsList, contact -> {
            Intent intent = new Intent(MessagesActivity.this, ChatActivity.class);
            intent.putExtra("current_user_id", currentUserId);
            intent.putExtra("current_user_nom", currentUserName);
            intent.putExtra("destinataire_id", contact.getUid());
            intent.putExtra("destinataire_nom", contact.getNom());
            startActivity(intent);
        });
        rvContacts.setAdapter(contactAdapter);

        // Recherche en direct au fur et à mesure de la saisie
        etSearchContact.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                contactAdapter.filtrer(s.toString());
                updateEmptyView();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void chargerInfosUtilisateurEtContacts() {
        showLoading(true);
        authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                if (utilisateur != null) {
                    currentUserId = utilisateur.getUid();
                    currentUserName = utilisateur.getNom();
                    currentUserRole = utilisateur.getRole();

                    // Adapter le texte de recherche selon le profil
                    if ("etudiant".equalsIgnoreCase(currentUserRole)) {
                        tilSearchContact.setHint("Rechercher un professeur (nom, matière)...");
                    } else {
                        tilSearchContact.setHint("Rechercher un étudiant (nom, filière)...");
                    }

                    chargerContacts(currentUserRole);
                } else {
                    showLoading(false);
                    updateEmptyView();
                }
            }

            @Override
            public void onFailure(String message) {
                showLoading(false);
                Toast.makeText(MessagesActivity.this, message, Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void chargerContacts(String role) {
        messageController.recupererContacts(role, new MessageController.ContactsFetchCallback() {
            @Override
            public void onSuccess(List<Utilisateur> contacts) {
                showLoading(false);
                contactsList.clear();
                contactsList.addAll(contacts);
                contactAdapter.updateList(contactsList);
                updateEmptyView();
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(MessagesActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void updateEmptyView() {
        if (contactAdapter.getItemCount() == 0) {
            tvEmptyContacts.setVisibility(View.VISIBLE);
            rvContacts.setVisibility(View.GONE);
            String query = etSearchContact.getText().toString().trim();
            if (!query.isEmpty()) {
                tvEmptyContacts.setText(R.string.empty_search_contacts);
            } else {
                tvEmptyContacts.setText(R.string.empty_contacts);
            }
        } else {
            tvEmptyContacts.setVisibility(View.GONE);
            rvContacts.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarContacts.setVisibility(View.VISIBLE);
            rvContacts.setVisibility(View.GONE);
            tvEmptyContacts.setVisibility(View.GONE);
        } else {
            progressBarContacts.setVisibility(View.GONE);
        }
    }
}