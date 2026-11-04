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
 * Activité d'accueil principale pour les Enseignants.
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

        recupererInfosUtilisateurConnecte();
        init();
    }

    private void recupererInfosUtilisateurConnecte() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("user_nom")) {
            nomEnseignant = intent.getStringExtra("user_nom");
        }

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
                        String infos = "Filières: " + filieresEnseignant.size() + " | Matières: " + matieresEnseignant.size();
                        tvInfosEnseignant.setText(infos);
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
        btnPublierCours.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(EnseignantHomeActivity.this, PublierCoursActivity.class);
                intent.putExtra("id_enseignant", idEnseignant);
                intent.putExtra("nom_enseignant", nomEnseignant);
                intent.putStringArrayListExtra("filieres_enseignant", filieresEnseignant);
                intent.putStringArrayListExtra("matieres_enseignant", matieresEnseignant);
                startActivity(intent);
            }
        });

        // Consulter mes documents
        btnMesDocuments.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(EnseignantHomeActivity.this, CoursActivity.class);
                intent.putExtra("user_role", "enseignant");
                intent.putExtra("id_enseignant", idEnseignant);
                startActivity(intent);
            }
        });

        // Saisir Notes
        btnSaisirNotes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(EnseignantHomeActivity.this, SaisieNotesActivity.class);
                intent.putExtra("id_enseignant", idEnseignant);
                intent.putStringArrayListExtra("filieres_enseignant", filieresEnseignant);
                intent.putStringArrayListExtra("matieres_enseignant", matieresEnseignant);
                startActivity(intent);
            }
        });

        // Consulter Comptes Rendus (Phase 4)
        btnConsulterCR.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(EnseignantHomeActivity.this, "Consultation des comptes rendus bientôt disponible (Phase 4)", Toast.LENGTH_SHORT).show();
            }
        });

        // Messagerie (Phase 4)
        btnMessagesEnseignant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(EnseignantHomeActivity.this, "Messagerie bientôt disponible (Phase 4)", Toast.LENGTH_SHORT).show();
            }
        });

        // Déconnexion
        btnDeconnexionEnseignant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authController.deconnexion();
                Intent intent = new Intent(EnseignantHomeActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }
}