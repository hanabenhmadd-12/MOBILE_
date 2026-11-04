package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;

/**
 * Activité de connexion de l'application UniConnect FSS.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnConnexion;
    private TextView tvGoToRegister;
    private ProgressBar progressBar;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authController = new AuthController();
        init();
        verifierSessionActive();
    }

    private void init() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnConnexion = findViewById(R.id.btnConnexion);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        progressBar = findViewById(R.id.progressBar);

        btnConnexion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tenterConnexion();
            }
        });

        tvGoToRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * Vérifie si un utilisateur est déjà connecté pour le rediriger automatiquement.
     */
    private void verifierSessionActive() {
        showLoading(true);
        authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                showLoading(false);
                redirigerVersAccueil(utilisateur);
            }

            @Override
            public void onFailure(String message) {
                showLoading(false);
                // Session non active, on reste sur l'écran de login
            }
        });
    }

    /**
     * Valide la saisie et effectue la tentative de connexion via AuthController.
     */
    private void tenterConnexion() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, getString(R.string.err_champs_vides), Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, getString(R.string.err_email_invalide), Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, getString(R.string.err_password_court), Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        authController.connexion(email, password, new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                showLoading(false);
                Toast.makeText(LoginActivity.this, getString(R.string.msg_connexion_reussie), Toast.LENGTH_SHORT).show();
                redirigerVersAccueil(utilisateur);
            }

            @Override
            public void onFailure(String message) {
                showLoading(false);
                String msgErr = String.format(getString(R.string.err_auth_failed), message);
                Toast.makeText(LoginActivity.this, msgErr, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Redirige l'utilisateur vers l'activité d'accueil appropriée selon son rôle.
     */
    private void redirigerVersAccueil(Utilisateur utilisateur) {
        if (utilisateur == null) return;

        Intent intent;
        if ("etudiant".equals(utilisateur.getRole())) {
            intent = new Intent(LoginActivity.this, EtudiantHomeActivity.class);
            intent.putExtra("user_nom", utilisateur.getNom());
            if (utilisateur instanceof Etudiant) {
                intent.putExtra("user_filiere", ((Etudiant) utilisateur).getFiliere());
            }
        } else {
            intent = new Intent(LoginActivity.this, EnseignantHomeActivity.class);
            intent.putExtra("user_nom", utilisateur.getNom());
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnConnexion.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnConnexion.setEnabled(true);
        }
    }
}