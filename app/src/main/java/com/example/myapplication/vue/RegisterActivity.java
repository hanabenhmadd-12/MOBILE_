package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Activité d'inscription optimisée avec affichage direct des erreurs dans l'interface,
 * ajout dynamique de matières personnalisées persistées en base de données pour les enseignants,
 * et animations professionnelles.
 */
public class RegisterActivity extends AppCompatActivity {

    private ScrollView scrollViewRegister;
    private View layoutHeaderRegister;

    // Bannière d'erreur dans l'interface
    private MaterialCardView cardErrorBanner;
    private TextView tvErrorMessage;
    private ImageView ivCloseError;
    private Button btnContinuerLocal;

    private MaterialCardView cardRegisterForm;
    private TextInputLayout tilNom;
    private TextInputLayout tilEmailRegister;
    private TextInputLayout tilPasswordRegister;
    private EditText etNom;
    private EditText etEmailRegister;
    private EditText etPasswordRegister;

    private RadioGroup rgRole;
    private RadioButton rbEtudiant;
    private RadioButton rbEnseignant;

    private LinearLayout layoutFiliereEtudiant;
    private Spinner spFiliereEtudiant;

    private LinearLayout layoutSelectionsEnseignant;
    private ChipGroup chipGroupFilieres;
    private ChipGroup chipGroupMatieres;

    // Ajout personnalisé de matière
    private TextInputLayout tilNouvelleMatiere;
    private EditText etNouvelleMatiere;
    private Button btnAjouterMatiere;

    private ProgressBar progressBarRegister;
    private Button btnInscription;
    private TextView tvGoToLogin;

    private final List<Chip> listChipsFilieres = new ArrayList<>();
    private final List<Chip> listChipsMatieres = new ArrayList<>();

    private AuthController authController;
    private LocalDatabaseHelper localDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        authController = new AuthController();
        localDatabase = LocalDatabaseHelper.getInstance(this);

        initViews();
        chargerMatieresEtFilieres();

        // Animations d'entrée en cascade
        UiMotion.animateScreen(findViewById(android.R.id.content));
        UiMotion.animateViewsCascade(layoutHeaderRegister, cardRegisterForm, btnInscription, tvGoToLogin);
    }

    private void initViews() {
        scrollViewRegister = findViewById(R.id.scrollViewRegister);
        layoutHeaderRegister = findViewById(R.id.layoutHeaderRegister);

        // Composants de la bannière d'erreur dans l'interface
        cardErrorBanner = findViewById(R.id.cardErrorBanner);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        ivCloseError = findViewById(R.id.ivCloseError);
        btnContinuerLocal = findViewById(R.id.btnContinuerLocal);

        ivCloseError.setOnClickListener(v -> masquerErreurInterface());
        btnContinuerLocal.setOnClickListener(v -> finaliserInscriptionLocale());

        cardRegisterForm = findViewById(R.id.cardRegisterForm);
        tilNom = findViewById(R.id.tilNom);
        tilEmailRegister = findViewById(R.id.tilEmailRegister);
        tilPasswordRegister = findViewById(R.id.tilPasswordRegister);

        etNom = findViewById(R.id.etNom);
        etEmailRegister = findViewById(R.id.etEmailRegister);
        etPasswordRegister = findViewById(R.id.etPasswordRegister);

        rgRole = findViewById(R.id.rgRole);
        rbEtudiant = findViewById(R.id.rbEtudiant);
        rbEnseignant = findViewById(R.id.rbEnseignant);

        layoutFiliereEtudiant = findViewById(R.id.layoutFiliereEtudiant);
        spFiliereEtudiant = findViewById(R.id.spFiliereEtudiant);

        layoutSelectionsEnseignant = findViewById(R.id.layoutSelectionsEnseignant);
        chipGroupFilieres = findViewById(R.id.chipGroupFilieres);
        chipGroupMatieres = findViewById(R.id.chipGroupMatieres);

        tilNouvelleMatiere = findViewById(R.id.tilNouvelleMatiere);
        etNouvelleMatiere = findViewById(R.id.etNouvelleMatiere);
        btnAjouterMatiere = findViewById(R.id.btnAjouterMatiere);

        progressBarRegister = findViewById(R.id.progressBarRegister);
        btnInscription = findViewById(R.id.btnInscription);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);

        // Spinner pour les filières Étudiant
        ArrayAdapter<CharSequence> adapterFilieres = ArrayAdapter.createFromResource(
                this, R.array.array_filieres, R.layout.spinner_item);
        adapterFilieres.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFiliereEtudiant.setAdapter(adapterFilieres);

        // Basculement de rôle avec animation fluide
        rgRole.setOnCheckedChangeListener((group, checkedId) -> {
            masquerErreurInterface();
            if (checkedId == R.id.rbEtudiant) {
                UiMotion.animateRoleSwitch(layoutSelectionsEnseignant, layoutFiliereEtudiant, null);
            } else if (checkedId == R.id.rbEnseignant) {
                UiMotion.animateRoleSwitch(layoutFiliereEtudiant, layoutSelectionsEnseignant, () -> {
                    scrollViewRegister.post(() -> scrollViewRegister.smoothScrollTo(0, btnInscription.getBottom()));
                });
            }
        });

        // Bouton pour ajouter une nouvelle matière personnalisée
        btnAjouterMatiere.setOnClickListener(v -> {
            UiMotion.animatePress(btnAjouterMatiere);
            ajouterNouvelleMatiere();
        });

        // Clic d'envoi du formulaire avec retour tactile
        btnInscription.setOnClickListener(v -> {
            UiMotion.animatePress(btnInscription);
            tenterInscription();
        });

        // Redirection vers Login
        tvGoToLogin.setOnClickListener(v -> {
            UiMotion.animatePress(tvGoToLogin);
            finish();
        });
    }

    /**
     * Charge toutes les filières et toutes les matières (par défaut + celles de la base de données).
     */
    private void chargerMatieresEtFilieres() {
        // Filières
        chipGroupFilieres.removeAllViews();
        listChipsFilieres.clear();
        String[] filieres = getResources().getStringArray(R.array.array_filieres);
        for (String f : filieres) {
            Chip chip = new Chip(this);
            chip.setText(f);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setCheckedIconVisible(true);
            chipGroupFilieres.addView(chip);
            listChipsFilieres.add(chip);
        }

        // Matières (depuis la base de données Firestore + SQLite)
        authController.recupererToutesLesMatieres(this, matieres -> {
            chipGroupMatieres.removeAllViews();
            listChipsMatieres.clear();
            for (String m : matieres) {
                ajouterChipMatiere(m, false);
            }
        });
    }

    /**
     * Ajoute un Chip matière dans le ChipGroup avec état coché garanti.
     */
    private Chip ajouterChipMatiere(String nomMatiere, boolean cocherParDefaut) {
        Chip chip = new Chip(this);
        chip.setText(nomMatiere);
        chip.setCheckable(true);
        chip.setClickable(true);
        chip.setCheckedIconVisible(true);
        chipGroupMatieres.addView(chip);
        listChipsMatieres.add(chip);
        if (cocherParDefaut) {
            chip.setChecked(true);
            UiMotion.animatePress(chip);
        }
        return chip;
    }

    /**
     * Ajoute une nouvelle matière saisie par l'enseignant, la coche immédiatement et la persiste en base.
     */
    private void ajouterNouvelleMatiere() {
        String nomMatiere = etNouvelleMatiere.getText().toString().trim();
        if (nomMatiere.isEmpty()) {
            tilNouvelleMatiere.setError(getString(R.string.err_matiere_vide));
            UiMotion.animateShake(tilNouvelleMatiere);
            return;
        }
        tilNouvelleMatiere.setError(null);

        // Si la matière existe déjà dans les choix, la cocher directement
        for (Chip c : listChipsMatieres) {
            if (c.getText().toString().equalsIgnoreCase(nomMatiere)) {
                c.setChecked(true);
                etNouvelleMatiere.setText("");
                masquerClavier();
                Toast.makeText(this, "Matière '" + c.getText() + "' sélectionnée !", Toast.LENGTH_SHORT).show();
                scrollViewRegister.post(() -> scrollViewRegister.smoothScrollTo(0, c.getTop()));
                return;
            }
        }

        // Sauvegarde immédiate en base de données et affichage sélectionné
        authController.ajouterNouvelleMatiere(nomMatiere, new AuthController.MatiereAddCallback() {
            @Override
            public void onSuccess(String matiere) {
                Chip chip = ajouterChipMatiere(matiere, true);
                etNouvelleMatiere.setText("");
                masquerClavier();
                String msg = "Matière '" + matiere + "' ajoutée et sélectionnée !";
                Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();

                // Défilement fluide vers la matière nouvellement sélectionnée
                scrollViewRegister.post(() -> scrollViewRegister.smoothScrollTo(0, chip.getTop()));
            }

            @Override
            public void onFailure(String message) {
                afficherErreurInterface("Impossible d'ajouter la matière : " + message, false);
            }
        });
    }

    private void masquerClavier() {
        try {
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
        } catch (Exception ignored) { }
    }

    /**
     * Affiche l'erreur clairement dans l'interface de l'application avec animation et défilement immédiat.
     */
    private void afficherErreurInterface(String message, boolean allowLocalFallback) {
        cardErrorBanner.setVisibility(View.VISIBLE);
        tvErrorMessage.setText(message);
        btnContinuerLocal.setVisibility(allowLocalFallback ? View.VISIBLE : View.GONE);
        UiMotion.animateShake(cardErrorBanner);
        scrollViewRegister.post(() -> scrollViewRegister.smoothScrollTo(0, cardErrorBanner.getTop()));
    }

    private void masquerErreurInterface() {
        cardErrorBanner.setVisibility(View.GONE);
    }

    /**
     * Traite et valide le formulaire d'inscription.
     */
    private void tenterInscription() {
        masquerErreurInterface();
        tilNom.setError(null);
        tilEmailRegister.setError(null);
        tilPasswordRegister.setError(null);

        String nom = etNom.getText().toString().trim();
        String email = etEmailRegister.getText().toString().trim();
        String password = etPasswordRegister.getText().toString().trim();

        if (nom.isEmpty()) {
            tilNom.setError(getString(R.string.err_champs_vides));
            afficherErreurInterface("Veuillez renseigner votre Nom et Prénom pour créer votre compte.", false);
            etNom.requestFocus();
            return;
        }

        if (nom.length() < 2) {
            tilNom.setError(getString(R.string.err_nom_court));
            afficherErreurInterface("Le nom et prénom doit comporter au moins 2 caractères.", false);
            etNom.requestFocus();
            return;
        }

        if (!nom.matches("^[a-zA-Zà-ÿÀ-Ÿ\\s'-]+$")) {
            tilNom.setError(getString(R.string.err_nom_invalide));
            afficherErreurInterface("Le nom et prénom ne doit contenir que des lettres, des espaces, des tirets ou des apostrophes.", false);
            etNom.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            tilEmailRegister.setError(getString(R.string.err_champs_vides));
            afficherErreurInterface("Veuillez renseigner votre adresse email.", false);
            etEmailRegister.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmailRegister.setError(getString(R.string.err_email_invalide));
            afficherErreurInterface("L'adresse email saisie n'a pas un format valide (ex: utilisateur@exemple.com).", false);
            etEmailRegister.requestFocus();
            return;
        }

        if (password.length() < 6) {
            tilPasswordRegister.setError(getString(R.string.err_password_court));
            afficherErreurInterface("Le mot de passe doit comporter au moins 6 caractères.", false);
            etPasswordRegister.requestFocus();
            return;
        }

        if (rbEtudiant.isChecked()) {
            String filiereSelected = spFiliereEtudiant.getSelectedItem() != null ?
                    spFiliereEtudiant.getSelectedItem().toString() : "LSI1";
            showLoading(true);
            authController.inscriptionEtudiant(nom, email, password, filiereSelected, new AuthController.AuthCallback() {
                @Override
                public void onSuccess(Utilisateur utilisateur) {
                    showLoading(false);
                    Toast.makeText(RegisterActivity.this, getString(R.string.msg_inscription_reussie), Toast.LENGTH_SHORT).show();
                    redirigerVersAccueil(utilisateur);
                }

                @Override
                public void onFailure(String message) {
                    showLoading(false);
                    afficherErreurInterface("Échec de l'inscription : " + message + "\n\nVous pouvez cliquer ci-dessous pour continuer en mode local.", true);
                }
            });
        } else if (rbEnseignant.isChecked()) {
            List<String> filieresSelectionnees = new ArrayList<>();
            for (Chip chip : listChipsFilieres) {
                if (chip.isChecked()) {
                    filieresSelectionnees.add(chip.getText().toString());
                }
            }

            List<String> matieresSelectionnees = new ArrayList<>();
            for (Chip chip : listChipsMatieres) {
                if (chip.isChecked()) {
                    matieresSelectionnees.add(chip.getText().toString());
                }
            }

            if (filieresSelectionnees.isEmpty()) {
                UiMotion.animateShake(chipGroupFilieres);
                afficherErreurInterface("Veuillez sélectionner au moins une filière pour l'enseignant.", false);
                return;
            }

            if (matieresSelectionnees.isEmpty()) {
                UiMotion.animateShake(chipGroupMatieres);
                afficherErreurInterface("Veuillez sélectionner au moins une matière enseignée (ou en ajouter une nouvelle via le champ ci-dessus).", false);
                return;
            }

            showLoading(true);
            authController.inscriptionEnseignant(nom, email, password, filieresSelectionnees, matieresSelectionnees, new AuthController.AuthCallback() {
                @Override
                public void onSuccess(Utilisateur utilisateur) {
                    showLoading(false);
                    Toast.makeText(RegisterActivity.this, getString(R.string.msg_inscription_reussie), Toast.LENGTH_SHORT).show();
                    redirigerVersAccueil(utilisateur);
                }

                @Override
                public void onFailure(String message) {
                    showLoading(false);
                    afficherErreurInterface("Erreur d'inscription réseau : " + message + "\n\nVous pouvez cliquer sur le bouton ci-dessous pour finaliser l'inscription immédiatement en mode local.", true);
                }
            });
        }
    }

    /**
     * Secours local permettant de finaliser l'inscription immédiatement sans dépendre de la clé Firebase.
     */
    private void finaliserInscriptionLocale() {
        String nom = etNom.getText().toString().trim();
        String email = etEmailRegister.getText().toString().trim();
        String password = etPasswordRegister.getText().toString().trim();
        String localUid = "local_" + UUID.randomUUID().toString().substring(0, 8);

        if (rbEtudiant.isChecked()) {
            String filiere = spFiliereEtudiant.getSelectedItem() != null ?
                    spFiliereEtudiant.getSelectedItem().toString() : "LSI1";
            Etudiant etudiant = new Etudiant(localUid, nom, email, filiere);
            localDatabase.saveLocalUser(etudiant, password);
            Toast.makeText(this, "Compte étudiant créé en base locale !", Toast.LENGTH_SHORT).show();
            redirigerVersAccueil(etudiant);
        } else {
            List<String> filieres = new ArrayList<>();
            for (Chip c : listChipsFilieres) if (c.isChecked()) filieres.add(c.getText().toString());
            List<String> matieres = new ArrayList<>();
            for (Chip c : listChipsMatieres) if (c.isChecked()) matieres.add(c.getText().toString());

            Enseignant enseignant = new Enseignant(localUid, nom, email, filieres, matieres);
            localDatabase.saveLocalUser(enseignant, password);
            for (String m : matieres) localDatabase.saveMatiere(m);
            Toast.makeText(this, "Compte enseignant créé en base locale !", Toast.LENGTH_SHORT).show();
            redirigerVersAccueil(enseignant);
        }
    }

    private void redirigerVersAccueil(Utilisateur utilisateur) {
        if (utilisateur == null) return;

        Intent intent;
        if ("etudiant".equals(utilisateur.getRole())) {
            intent = new Intent(RegisterActivity.this, EtudiantHomeActivity.class);
            intent.putExtra("user_nom", utilisateur.getNom());
            if (utilisateur instanceof Etudiant) {
                intent.putExtra("user_filiere", ((Etudiant) utilisateur).getFiliere());
            }
        } else {
            intent = new Intent(RegisterActivity.this, EnseignantHomeActivity.class);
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
            progressBarRegister.setVisibility(View.VISIBLE);
            btnInscription.setEnabled(false);
            btnInscription.setAlpha(0.6f);
        } else {
            progressBarRegister.setVisibility(View.GONE);
            btnInscription.setEnabled(true);
            btnInscription.setAlpha(1.0f);
        }
    }
}
