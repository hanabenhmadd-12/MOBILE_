package com.example.myapplication.vue;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.controller.CompteRenduController;
import com.example.myapplication.controller.DocumentController;
import com.example.myapplication.model.CompteRendu;
import com.example.myapplication.model.Document;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité permettant à un étudiant de déposer un compte rendu pour un TP.
 */
public class DeposerCRActivity extends AppCompatActivity {

    private Spinner spDocumentsEtudiant;
    private Button btnChoisirFichierCR;
    private TextView tvNomFichierCRSelectionne;
    private ProgressBar progressBarDeposerCR;
    private Button btnEnvoyerCR;

    private Uri selectedFileUri;
    private String selectedFileName;

    private String idEtudiant;
    private String nomEtudiant;
    private String filiereEtudiant;

    private DocumentController documentController;
    private CompteRenduController compteRenduController;
    private AuthController authController;

    private List<Document> documentsList;
    private List<String> documentsTitles;

    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deposer_cr);

        documentController = new DocumentController();
        compteRenduController = new CompteRenduController();
        authController = new AuthController();

        documentsList = new ArrayList<>();
        documentsTitles = new ArrayList<>();

        initPickerLauncher();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerProfilEtDocuments();
    }

    private void initPickerLauncher() {
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                            selectedFileUri = result.getData().getData();
                            if (selectedFileUri != null) {
                                selectedFileName = obtenirNomFichier(selectedFileUri);
                                tvNomFichierCRSelectionne.setText(selectedFileName);
                            }
                        }
                    }
                }
        );
    }

    private void init() {
        spDocumentsEtudiant = findViewById(R.id.spDocumentsEtudiant);
        btnChoisirFichierCR = findViewById(R.id.btnChoisirFichierCR);
        tvNomFichierCRSelectionne = findViewById(R.id.tvNomFichierCRSelectionne);
        progressBarDeposerCR = findViewById(R.id.progressBarDeposerCR);
        btnEnvoyerCR = findViewById(R.id.btnEnvoyerCR);

        btnChoisirFichierCR.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnChoisirFichierCR);
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                filePickerLauncher.launch(intent);
            }
        });

        btnEnvoyerCR.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnEnvoyerCR);
                envoyerCompteRendu();
            }
        });
    }

    private void chargerProfilEtDocuments() {
        showLoading(true);
        authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                if (utilisateur != null) {
                    idEtudiant = utilisateur.getUid();
                    nomEtudiant = utilisateur.getNom();
                    if (utilisateur instanceof Etudiant) {
                        filiereEtudiant = ((Etudiant) utilisateur).getFiliere();
                    }
                }

                if (filiereEtudiant != null) {
                    chargerDocumentsFiliere(filiereEtudiant);
                } else {
                    showLoading(false);
                    Toast.makeText(DeposerCRActivity.this, R.string.err_filiere_etudiant_introuvable, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(String message) {
                showLoading(false);
                Toast.makeText(DeposerCRActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void chargerDocumentsFiliere(String filiere) {
        documentController.recupererDocumentsParFiliere(filiere, new DocumentController.DocumentFetchCallback() {
            @Override
            public void onSuccess(List<Document> documents) {
                showLoading(false);
                documentsList.clear();
                documentsTitles.clear();

                for (Document d : documents) {
                    documentsList.add(d);
                    documentsTitles.add(getString(R.string.label_document_spinner_item,
                            d.getTitre(), d.getMatiere()));
                }

                if (documentsTitles.isEmpty()) {
                    documentsTitles.add(getString(R.string.empty_documents));
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(DeposerCRActivity.this,
                        android.R.layout.simple_spinner_item, documentsTitles);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spDocumentsEtudiant.setAdapter(adapter);
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(DeposerCRActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String obtenirNomFichier(Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        if (result == null) {
            result = uri.getPath();
            if (result != null) {
                int cut = result.lastIndexOf('/');
                if (cut != -1) result = result.substring(cut + 1);
            }
        }
        return result != null ? result : getString(R.string.fallback_compte_rendu_file);
    }

    private void envoyerCompteRendu() {
        if (selectedFileUri == null) {
            Toast.makeText(this, getString(R.string.err_fichier_requis), Toast.LENGTH_SHORT).show();
            return;
        }

        if (documentsList.isEmpty()) {
            Toast.makeText(this, R.string.err_document_requis, Toast.LENGTH_SHORT).show();
            return;
        }

        int pos = spDocumentsEtudiant.getSelectedItemPosition();
        if (pos < 0 || pos >= documentsList.size()) {
            Toast.makeText(this, R.string.err_document_invalide, Toast.LENGTH_SHORT).show();
            return;
        }

        Document selectedDoc = documentsList.get(pos);

        showLoading(true);
        compteRenduController.deposerCompteRendu(selectedFileUri, selectedFileName, idEtudiant, nomEtudiant,
                selectedDoc.getId(), selectedDoc.getTitre(), new CompteRenduController.CompteRenduUploadCallback() {
                    @Override
                    public void onSuccess(CompteRendu compteRendu) {
                        showLoading(false);
                        Toast.makeText(DeposerCRActivity.this, getString(R.string.msg_cr_depose_succes), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        showLoading(false);
                        Toast.makeText(DeposerCRActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarDeposerCR.setVisibility(View.VISIBLE);
            btnEnvoyerCR.setEnabled(false);
            btnChoisirFichierCR.setEnabled(false);
        } else {
            progressBarDeposerCR.setVisibility(View.GONE);
            btnEnvoyerCR.setEnabled(true);
            btnChoisirFichierCR.setEnabled(true);
        }
    }
}
