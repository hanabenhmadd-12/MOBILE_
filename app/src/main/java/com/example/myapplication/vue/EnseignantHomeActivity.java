package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Utilisateur;

import java.util.ArrayList;

/**
 * Activité d'accueil principale pour les Enseignants avec dashboard animé et gestion dynamique des filières/matières.
 */
public class EnseignantHomeActivity extends AppCompatActivity {

    private TextView tvNomEnseignant;
    private TextView tvInfosEnseignant;

    private Button btnPublierCours;
    private Button btnMesDocuments;
    private Button btnSaisirNotes;
    private Button btnConsulterCR;
    private Button btnMessagesEnseignant;
    private Button btnDeconnexionEnseignant;

    private String idEnseignant;
    private String nomEnseignant;
    private ArrayList<String> filieresEnseignant;
    private ArrayList<String> matieresEnseignant;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_enseignant_home);

        authController = new AuthController();
        filieresEnseignant = new ArrayList<>();
        matieresEnseignant = new ArrayList<>();

        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        UiMotion.animateViewsCascade(btnPublierCours, btnMesDocuments, btnSaisirNotes, btnConsulterCR, btnMessagesEnseignant, btnDeconnexionEnseignant);

        recupererDonneesIntent();
        recupererInfosUtilisateurConnecte();
    }

    private void recupererDonneesIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            if (intent.hasExtra("user_nom")) {
                nomEnseignant = intent.getStringExtra("user_nom");
                tvNomEnseignant.setText(getString(R.string.welcome_enseignant, nomEnseignant));
            }
            if (intent.hasExtra("filieres_enseignant")) {
                ArrayList<String> fList = intent.getStringArrayListExtra("filieres_enseignant");
                if (fList != null) {
                    filieresEnseignant.clear();
                    filieresEnseignant.addAll(fList);
                }
            }
            if (intent.hasExtra("matieres_enseignant")) {
                ArrayList<String> mList = intent.getStringArrayListExtra("matieres_enseignant");
                if (mList != null) {
                    matieresEnseignant.clear();
                    matieresEnseignant.addAll(mList);
                }
            }
            if (!filieresEnseignant.isEmpty() || !matieresEnseignant.isEmpty()) {
                tvInfosEnseignant.setText(getString(R.string.label_enseignant_infos,
                        filieresEnseignant.size(), matieresEnseignant.size()));
            }
        }
    }

    private void recupererInfosUtilisateurConnecte() {
        authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                if (utilisateur != null) {
                    idEnseignant = utilisateur.getUid();
                    nomEnseignant = utilisateur.getNom();
                    tvNomEnseignant.setText(getString(R.string.welcome_enseignant, nomEnseignant));

                    if (utilisateur instanceof Enseignant) {
                        Enseignant e = (Enseignant) utilisateur;
                        if (e.getFilieres() != null) {
                            filieresEnseignant.clear();
                            filieresEnseignant.addAll(e.getFilieres());
                        }
                        if (e.getMatieres() != null) {
                            matieresEnseignant.clear();
                            matieresEnseignant.addAll(e.getMatieres());
                        }
                        tvInfosEnseignant.setText(getString(R.string.label_enseignant_infos,
                                filieresEnseignant.size(), matieresEnseignant.size()));
                    }
                }
            }

            @Override
            public void onFailure(String message) {
                // Erreur de récupération
            }
        });
    }

    private void init() {
        tvNomEnseignant = findViewById(R.id.tvNomEnseignant);
        tvInfosEnseignant = findViewById(R.id.tvInfosEnseignant);

        btnPublierCours = findViewById(R.id.btnPublierCours);
        btnMesDocuments = findViewById(R.id.btnMesDocuments);
        btnSaisirNotes = findViewById(R.id.btnSaisirNotes);
        btnConsulterCR = findViewById(R.id.btnConsulterCR);
        btnMessagesEnseignant = findViewById(R.id.btnMessagesEnseignant);
        btnDeconnexionEnseignant = findViewById(R.id.btnDeconnexionEnseignant);

        if (nomEnseignant != null) {
            tvNomEnseignant.setText(getString(R.string.welcome_enseignant, nomEnseignant));
        }

        // Publier un Cours/TP
        btnPublierCours.setOnClickListener(v -> {
            UiMotion.animatePress(btnPublierCours);
            Intent intent = new Intent(EnseignantHomeActivity.this, PublierCoursActivity.class);
            intent.putExtra("id_enseignant", idEnseignant);
            intent.putExtra("nom_enseignant", nomEnseignant);
            intent.putStringArrayListExtra("filieres_enseignant", filieresEnseignant);
            intent.putStringArrayListExtra("matieres_enseignant", matieresEnseignant);
            startActivity(intent);
        });

        // Consulter mes documents
        btnMesDocuments.setOnClickListener(v -> {
            UiMotion.animatePress(btnMesDocuments);
            Intent intent = new Intent(EnseignantHomeActivity.this, CoursActivity.class);
            intent.putExtra("user_role", "enseignant");
            intent.putExtra("id_enseignant", idEnseignant);
            startActivity(intent);
        });

        // Saisir Notes
        btnSaisirNotes.setOnClickListener(v -> {
            UiMotion.animatePress(btnSaisirNotes);
            Intent intent = new Intent(EnseignantHomeActivity.this, SaisieNotesActivity.class);
            intent.putExtra("id_enseignant", idEnseignant);
            intent.putStringArrayListExtra("filieres_enseignant", filieresEnseignant);
            intent.putStringArrayListExtra("matieres_enseignant", matieresEnseignant);
            startActivity(intent);
        });

        // Consulter Comptes Rendus
        btnConsulterCR.setOnClickListener(v -> {
            UiMotion.animatePress(btnConsulterCR);
            Intent intent = new Intent(EnseignantHomeActivity.this, ConsulterCRActivity.class);
            startActivity(intent);
        });

        // Messagerie
        btnMessagesEnseignant.setOnClickListener(v -> {
            UiMotion.animatePress(btnMessagesEnseignant);
            Intent intent = new Intent(EnseignantHomeActivity.this, MessagesActivity.class);
            startActivity(intent);
        });

        // Déconnexion
        btnDeconnexionEnseignant.setOnClickListener(v -> {
            UiMotion.animatePress(btnDeconnexionEnseignant);
            authController.deconnexion();
            Intent intent = new Intent(EnseignantHomeActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
