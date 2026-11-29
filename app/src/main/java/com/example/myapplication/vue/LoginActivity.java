package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;

/**
 * Activité de connexion de l'application UniConnect FSS avec animations fluides et validation visuelle.
 */
public class LoginActivity extends AppCompatActivity {

    private View layoutHeaderLogin;
    private MaterialCardView cardErrorBannerLogin;
    private TextView tvErrorMessageLogin;
    private ImageView ivCloseErrorLogin;
    private MaterialCardView cardLoginForm;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private EditText etEmail;
    private EditText etPassword;
    private Button btnConnexion;
    private TextView tvGoToRegister;
    private TextView tvForgotPassword;
    private ProgressBar progressBar;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authController = new AuthController();
        init();

        // Animations d'entrée
        UiMotion.animateScreen(findViewById(android.R.id.content));
        UiMotion.animateViewsCascade(layoutHeaderLogin, cardLoginForm, btnConnexion, tvGoToRegister);

        verifierSessionActive();
    }

    private void init() {
        layoutHeaderLogin = findViewById(R.id.layoutHeaderLogin);
        cardErrorBannerLogin = findViewById(R.id.cardErrorBannerLogin);
        tvErrorMessageLogin = findViewById(R.id.tvErrorMessageLogin);
        ivCloseErrorLogin = findViewById(R.id.ivCloseErrorLogin);

        if (ivCloseErrorLogin != null) {
            ivCloseErrorLogin.setOnClickListener(v -> cardErrorBannerLogin.setVisibility(View.GONE));
        }

        cardLoginForm = findViewById(R.id.cardLoginForm);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnConnexion = findViewById(R.id.btnConnexion);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        progressBar = findViewById(R.id.progressBar);

        btnConnexion.setOnClickListener(v -> {
            UiMotion.animatePress(btnConnexion);
            tenterConnexion();
        });

        tvGoToRegister.setOnClickListener(v -> {
            UiMotion.animatePress(tvGoToRegister);
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        if (tvForgotPassword != null) {
            tvForgotPassword.setOnClickListener(v -> {
                UiMotion.animatePress(tvForgotPassword);
                demanderReinitialisationMotDePasse();
            });
        }
    }

    private void demanderReinitialisationMotDePasse() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_recuperer_mdp, null);
        builder.setView(dialogView);
        final android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        final com.google.android.material.textfield.TextInputEditText etResetEmail = dialogView.findViewById(R.id.etResetEmail);
        final com.google.android.material.textfield.TextInputEditText etResetNewPassword = dialogView.findViewById(R.id.etResetNewPassword);
        final com.google.android.material.textfield.TextInputEditText etResetConfirmPassword = dialogView.findViewById(R.id.etResetConfirmPassword);
        final TextView tvResetError = dialogView.findViewById(R.id.tvResetError);
        Button btnAnnuler = dialogView.findViewById(R.id.btnAnnulerReset);
        Button btnValider = dialogView.findViewById(R.id.btnValiderReset);

        String emailActuel = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (!emailActuel.isEmpty()) {
            etResetEmail.setText(emailActuel);
        }

        btnAnnuler.setOnClickListener(v -> dialog.dismiss());

        btnValider.setOnClickListener(v -> {
            String email = etResetEmail.getText() != null ? etResetEmail.getText().toString().trim() : "";
            String newPass = etResetNewPassword.getText() != null ? etResetNewPassword.getText().toString().trim() : "";
            String confirmPass = etResetConfirmPassword.getText() != null ? etResetConfirmPassword.getText().toString().trim() : "";

            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tvResetError.setVisibility(View.VISIBLE);
                tvResetError.setText(getString(R.string.err_email_invalide));
                return;
            }

            if (newPass.length() < 6) {
                tvResetError.setVisibility(View.VISIBLE);
                tvResetError.setText(getString(R.string.err_password_court));
                return;
            }

            if (!newPass.equals(confirmPass)) {
                tvResetError.setVisibility(View.VISIBLE);
                tvResetError.setText("Les mots de passe ne correspondent pas.");
                return;
            }

            tvResetError.setVisibility(View.GONE);

            authController.reinitialiserMotDePasse(email, newPass, new AuthController.ResetPasswordCallback() {
                @Override
                public void onSuccess(String message) {
                    dialog.dismiss();
                    etEmail.setText(email);
                    etPassword.setText(newPass);
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                }

                @Override
                public void onFailure(String errorMessage) {
                    tvResetError.setVisibility(View.VISIBLE);
                    tvResetError.setText(errorMessage);
                }
            });
        });

        dialog.show();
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
        if (cardErrorBannerLogin != null) cardErrorBannerLogin.setVisibility(View.GONE);
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.err_champs_vides));
            afficherErreur("Veuillez renseigner votre adresse email.");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_email_invalide));
            afficherErreur("L'adresse email n'a pas un format valide (ex: utilisateur@exemple.com).");
            etEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.err_password_court));
            afficherErreur("Le mot de passe doit comporter au moins 6 caractères.");
            etPassword.requestFocus();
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
                afficherErreur("Échec de connexion : " + message);
            }
        });
    }

    private void afficherErreur(String msg) {
        if (cardErrorBannerLogin != null && tvErrorMessageLogin != null) {
            cardErrorBannerLogin.setVisibility(View.VISIBLE);
            tvErrorMessageLogin.setText(msg);
            UiMotion.animateShake(cardErrorBannerLogin);
        } else {
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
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
            if (utilisateur instanceof Enseignant) {
                Enseignant e = (Enseignant) utilisateur;
                if (e.getFilieres() != null) {
                    intent.putStringArrayListExtra("filieres_enseignant", new ArrayList<>(e.getFilieres()));
                }
                if (e.getMatieres() != null) {
                    intent.putStringArrayListExtra("matieres_enseignant", new ArrayList<>(e.getMatieres()));
                }
            }
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnConnexion.setEnabled(false);
            btnConnexion.setAlpha(0.6f);
        } else {
            progressBar.setVisibility(View.GONE);
            btnConnexion.setEnabled(true);
            btnConnexion.setAlpha(1.0f);
        }
    }
}
