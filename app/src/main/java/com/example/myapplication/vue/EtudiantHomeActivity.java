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

/**
 * Activité d'accueil principale pour les Étudiants.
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
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            nomEtudiant = intent.getStringExtra("user_nom");
            filiereEtudiant = intent.getStringExtra("user_filiere");
        }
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
            String labelFiliere = getString(R.string.label_filiere) + " " + filiereEtudiant;
            tvFiliereEtudiant.setText(labelFiliere);
        }

        // Action : Consulter Cours & TPs
        btnConsulterCours.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(EtudiantHomeActivity.this, CoursActivity.class);
                intent.putExtra("user_role", "etudiant");
                intent.putExtra("user_filiere", filiereEtudiant);
                startActivity(intent);
            }
        });

        // Action : Consulter Notes
        btnConsulterNotes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(EtudiantHomeActivity.this, NotesActivity.class);
                startActivity(intent);
            }
        });

        // Action : Déposer Compte Rendu (Phase 4)
        btnDeposerCR.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(EtudiantHomeActivity.this, "Dépôt de compte rendu bientôt disponible (Phase 4)", Toast.LENGTH_SHORT).show();
            }
        });

        // Action : Messagerie (Phase 4)
        btnMessagesEtudiant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(EtudiantHomeActivity.this, "Messagerie bientôt disponible (Phase 4)", Toast.LENGTH_SHORT).show();
            }
        });

        // Action : Déconnexion
        btnDeconnexionEtudiant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authController.deconnexion();
                Intent intent = new Intent(EtudiantHomeActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }
}