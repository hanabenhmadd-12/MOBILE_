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
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;

/**
 * Activité d'accueil principale pour les Étudiants avec rechargement automatique du profil et animations fluides.
 */
public class EtudiantHomeActivity extends AppCompatActivity {

    private TextView tvNomEtudiant;
    private TextView tvFiliereEtudiant;

    private Button btnConsulterCours;
    private Button btnConsulterNotes;
    private Button btnDeposerCR;
    private Button btnMessagesEtudiant;
    private Button btnDeconnexionEtudiant;

    private String nomEtudiant;
    private String filiereEtudiant;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_etudiant_home);

        authController = new AuthController();
        recupererIntentData();
        init();

        UiMotion.animateScreen(findViewById(android.R.id.content));
        UiMotion.animateViewsCascade(btnConsulterCours, btnConsulterNotes, btnDeposerCR, btnMessagesEtudiant, btnDeconnexionEtudiant);

        // Si la filière n'est pas dans l'intent (ex: relance de l'app), on la récupère du profil Firestore
        if (filiereEtudiant == null || nomEtudiant == null) {
            chargerProfilEtudiant();
        }
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            nomEtudiant = intent.getStringExtra("user_nom");
            filiereEtudiant = intent.getStringExtra("user_filiere");
        }
    }

    private void chargerProfilEtudiant() {
        authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                if (utilisateur != null) {
                    nomEtudiant = utilisateur.getNom();
                    tvNomEtudiant.setText(getString(R.string.welcome_etudiant, nomEtudiant));

                    if (utilisateur instanceof Etudiant) {
                        filiereEtudiant = ((Etudiant) utilisateur).getFiliere();
                        tvFiliereEtudiant.setText(getString(R.string.label_filiere_value, filiereEtudiant));
                    }
                }
            }

            @Override
            public void onFailure(String message) {
                // Pas de profil connecté
            }
        });
    }

    private void init() {
        tvNomEtudiant = findViewById(R.id.tvNomEtudiant);
        tvFiliereEtudiant = findViewById(R.id.tvFiliereEtudiant);

        btnConsulterCours = findViewById(R.id.btnConsulterCours);
        btnConsulterNotes = findViewById(R.id.btnConsulterNotes);
        btnDeposerCR = findViewById(R.id.btnDeposerCR);
        btnMessagesEtudiant = findViewById(R.id.btnMessagesEtudiant);
        btnDeconnexionEtudiant = findViewById(R.id.btnDeconnexionEtudiant);

        if (nomEtudiant != null) {
            tvNomEtudiant.setText(getString(R.string.welcome_etudiant, nomEtudiant));
        }
        if (filiereEtudiant != null) {
            tvFiliereEtudiant.setText(getString(R.string.label_filiere_value, filiereEtudiant));
        }

        // Action : Consulter Cours & TPs
        btnConsulterCours.setOnClickListener(v -> {
            UiMotion.animatePress(btnConsulterCours);
            Intent intent = new Intent(EtudiantHomeActivity.this, CoursActivity.class);
            intent.putExtra("user_role", "etudiant");
            intent.putExtra("user_filiere", filiereEtudiant);
            startActivity(intent);
        });

        // Action : Consulter Notes
        btnConsulterNotes.setOnClickListener(v -> {
            UiMotion.animatePress(btnConsulterNotes);
            Intent intent = new Intent(EtudiantHomeActivity.this, NotesActivity.class);
            startActivity(intent);
        });

        // Action : Déposer Compte Rendu
        btnDeposerCR.setOnClickListener(v -> {
            UiMotion.animatePress(btnDeposerCR);
            Intent intent = new Intent(EtudiantHomeActivity.this, DeposerCRActivity.class);
            startActivity(intent);
        });

        // Action : Messagerie
        btnMessagesEtudiant.setOnClickListener(v -> {
            UiMotion.animatePress(btnMessagesEtudiant);
            Intent intent = new Intent(EtudiantHomeActivity.this, MessagesActivity.class);
            startActivity(intent);
        });

        // Action : Déconnexion
        btnDeconnexionEtudiant.setOnClickListener(v -> {
            UiMotion.animatePress(btnDeconnexionEtudiant);
            authController.deconnexion();
            Intent intent = new Intent(EtudiantHomeActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
