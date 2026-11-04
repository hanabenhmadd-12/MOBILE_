package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité d'inscription avec formulaire dynamique selon le rôle (Étudiant ou Enseignant).
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText etNom;
    private EditText etEmailRegister;
    private EditText etPasswordRegister;
    private RadioGroup rgRole;
    private RadioButton rbEtudiant;
    private RadioButton rbEnseignant;

    private LinearLayout layoutFiliereEtudiant;
    private Spinner spFiliereEtudiant;

    private LinearLayout layoutSelectionsEnseignant;
    private LinearLayout containerFilieresCheckboxes;
    private LinearLayout containerMatieresCheckboxes;

    private ProgressBar progressBarRegister;
    private Button btnInscription;
    private TextView tvGoToLogin;

    private List<CheckBox> listCbFilieres;
    private List<CheckBox> listCbMatieres;

    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        authController = new AuthController();
        listCbFilieres = new ArrayList<>();
        listCbMatieres = new ArrayList<>();

        init();
        creerCheckboxesDynamiques();
    }

    private void init() {
        etNom = findViewById(R.id.etNom);
        etEmailRegister = findViewById(R.id.etEmailRegister);
        etPasswordRegister = findViewById(R.id.etPasswordRegister);
        rgRole = findViewById(R.id.rgRole);
        rbEtudiant = findViewById(R.id.rbEtudiant);
        rbEnseignant = findViewById(R.id.rbEnseignant);

        layoutFiliereEtudiant = findViewById(R.id.layoutFiliereEtudiant);
        spFiliereEtudiant = findViewById(R.id.spFiliereEtudiant);

        layoutSelectionsEnseignant = findViewById(R.id.layoutSelectionsEnseignant);
        containerFilieresCheckboxes = findViewById(R.id.containerFilieresCheckboxes);
        containerMatieresCheckboxes = findViewById(R.id.containerMatieresCheckboxes);

        progressBarRegister = findViewById(R.id.progressBarRegister);
        btnInscription = findViewById(R.id.btnInscription);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);

        // Spinner pour les filières Étudiant
        ArrayAdapter<CharSequence> adapterFilieres = ArrayAdapter.createFromResource(
                this, R.array.array_filieres, android.R.layout.simple_spinner_item);
        adapterFilieres.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiliereEtudiant.setAdapter(adapterFilieres);

        // Listener pour le changement de rôle
        rgRole.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rbEtudiant) {
                    layoutFiliereEtudiant.setVisibility(View.VISIBLE);
                    layoutSelectionsEnseignant.setVisibility(View.GONE);
                } else if (checkedId == R.id.rbEnseignant) {
                    layoutFiliereEtudiant.setVisibility(View.GONE);
                    layoutSelectionsEnseignant.setVisibility(View.VISIBLE);
                }
            }
        });

        // Click sur le bouton s'inscrire
        btnInscription.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tenterInscription();
            }
        });

        // Click sur "Déjà un compte"
        tvGoToLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    /**
     * Génère dynamiquement les CheckBoxes des filières et des matières pour l'enseignant.
     */
    private void creerCheckboxesDynamiques() {
        String[] filieres = getResources().getStringArray(R.array.array_filieres);
        for (String f : filieres) {
            CheckBox cb = new CheckBox(this);
            cb.setText(f);
            containerFilieresCheckboxes.addView(cb);
            listCbFilieres.add(cb);
        }

        String[] matieres = getResources().getStringArray(R.array.array_matieres);
        for (String m : matieres) {
            CheckBox cb = new CheckBox(this);
            cb.setText(m);
            containerMatieresCheckboxes.addView(cb);
            listCbMatieres.add(cb);
        }
    }

    /**
     * Traite et valide le formulaire d'inscription.
     */
    private void tenterInscription() {
        String nom = etNom.getText().toString().trim();
        String email = etEmailRegister.getText().toString().trim();
        String password = etPasswordRegister.getText().toString().trim();

        if (nom.isEmpty() || email.isEmpty() || password.isEmpty()) {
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

        if (rbEtudiant.isChecked()) {
            String filiereSelected = spFiliereEtudiant.getSelectedItem().toString();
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
                    String msgErr = String.format(getString(R.string.err_auth_failed), message);
                    Toast.makeText(RegisterActivity.this, msgErr, Toast.LENGTH_LONG).show();
                }
            });
        } else if (rbEnseignant.isChecked()) {
            List<String> filieresSelectionnees = new ArrayList<>();
            for (CheckBox cb : listCbFilieres) {
                if (cb.isChecked()) {
                    filieresSelectionnees.add(cb.getText().toString());
                }
            }

            List<String> matieresSelectionnees = new ArrayList<>();
            for (CheckBox cb : listCbMatieres) {
                if (cb.isChecked()) {
                    matieresSelectionnees.add(cb.getText().toString());
                }
            }

            if (filieresSelectionnees.isEmpty()) {
                Toast.makeText(this, getString(R.string.err_filiere_non_selectionnee), Toast.LENGTH_SHORT).show();
                return;
            }

            if (matieresSelectionnees.isEmpty()) {
                Toast.makeText(this, getString(R.string.err_matiere_non_selectionnee), Toast.LENGTH_SHORT).show();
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
                    String msgErr = String.format(getString(R.string.err_auth_failed), message);
                    Toast.makeText(RegisterActivity.this, msgErr, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void redirigerVersAccueil(Utilisateur utilisateur) {
        Intent intent;
        if ("etudiant".equals(utilisateur.getRole())) {
            intent = new Intent(RegisterActivity.this, EtudiantHomeActivity.class);
            intent.putExtra("user_nom", utilisateur.getNom());
        } else {
            intent = new Intent(RegisterActivity.this, EnseignantHomeActivity.class);
            intent.putExtra("user_nom", utilisateur.getNom());
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarRegister.setVisibility(View.VISIBLE);
            btnInscription.setEnabled(false);
        } else {
            progressBarRegister.setVisibility(View.GONE);
            btnInscription.setEnabled(true);
        }
    }
}