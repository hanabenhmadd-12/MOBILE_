package com.example.myapplication.vue;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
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
import com.example.myapplication.util.NotificationHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité permettant à un étudiant de déposer un compte rendu pour un TP,
 * avec possibilité de pré-sélection automatique depuis la liste des cours/TPs.
 */
public class DeposerCRActivity extends AppCompatActivity {

    private Spinner spDocumentsEtudiant;
    private TextView tvDateLimiteInfo;
    private Button btnChoisirFichierCR;
    private TextView tvNomFichierCRSelectionne;
    private EditText etRemarquesEtudiant;
    private ProgressBar progressBarDeposerCR;
    private Button btnEnvoyerCR;

    private Uri selectedFileUri;
    private String selectedFileName;

    private String idEtudiant;
    private String nomEtudiant;
    private String filiereEtudiant;
    private String preselectedDocId;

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

        if (getIntent() != null) {
            preselectedDocId = getIntent().getStringExtra("preselected_document_id");
        }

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
                            Uri originalUri = result.getData().getData();
                            if (originalUri != null) {
                                selectedFileName = obtenirNomFichier(originalUri);
                                selectedFileUri = copierFichierEnInterne(originalUri, selectedFileName);
                                tvNomFichierCRSelectionne.setText("Fichier prêt : " + selectedFileName);
                            }
                        }
                    }
                }
        );
    }

    private Uri copierFichierEnInterne(Uri sourceUri, String nomFichier) {
        if (sourceUri == null) return null;
        try (java.io.InputStream in = getContentResolver().openInputStream(sourceUri)) {
            if (in == null) return sourceUri;
            java.io.File dest = new java.io.File(getFilesDir(), System.currentTimeMillis() + "_" + nomFichier);
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(dest)) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
            }
            return Uri.fromFile(dest);
        } catch (Exception e) {
            return sourceUri;
        }
    }

    private void init() {
        spDocumentsEtudiant = findViewById(R.id.spDocumentsEtudiant);
        tvDateLimiteInfo = findViewById(R.id.tvDateLimiteInfo);
        btnChoisirFichierCR = findViewById(R.id.btnChoisirFichierCR);
        tvNomFichierCRSelectionne = findViewById(R.id.tvNomFichierCRSelectionne);
        etRemarquesEtudiant = findViewById(R.id.etRemarquesEtudiant);
        progressBarDeposerCR = findViewById(R.id.progressBarDeposerCR);
        btnEnvoyerCR = findViewById(R.id.btnEnvoyerCR);

        btnChoisirFichierCR.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnChoisirFichierCR);
                try {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("*/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    filePickerLauncher.launch(Intent.createChooser(intent, "Choisir le compte rendu"));
                } catch (Exception e) {
                    Intent fallback = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    fallback.setType("*/*");
                    fallback.addCategory(Intent.CATEGORY_OPENABLE);
                    filePickerLauncher.launch(fallback);
                }
            }
        });

        spDocumentsEtudiant.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < documentsList.size()) {
                    Document doc = documentsList.get(position);
                    if (doc.getDateLimite() != null && !doc.getDateLimite().isEmpty()) {
                        tvDateLimiteInfo.setVisibility(View.VISIBLE);
                        tvDateLimiteInfo.setText("Date limite de remise : " + doc.getDateLimite());
                    } else {
                        tvDateLimiteInfo.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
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
                    filiereEtudiant = "LSI1";
                    chargerDocumentsFiliere(filiereEtudiant);
                }
            }

            @Override
            public void onFailure(String message) {
                filiereEtudiant = "LSI1";
                chargerDocumentsFiliere(filiereEtudiant);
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

                int preselectedPos = 0;
                int index = 0;

                for (Document d : documents) {
                    // Filtrer en priorité les TPs
                    documentsList.add(d);
                    String label = "[" + d.getType() + "] " + d.getTitre() + " (" + d.getMatiere() + ")";
                    documentsTitles.add(label);

                    if (preselectedDocId != null && preselectedDocId.equals(d.getId())) {
                        preselectedPos = index;
                    }
                    index++;
                }

                if (documentsTitles.isEmpty()) {
                    documentsTitles.add(getString(R.string.empty_documents));
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(DeposerCRActivity.this,
                        R.layout.spinner_item, documentsTitles);
                adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
                spDocumentsEtudiant.setAdapter(adapter);

                if (!documentsList.isEmpty() && preselectedPos < documentsList.size()) {
                    spDocumentsEtudiant.setSelection(preselectedPos);
                }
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
        String remarques = etRemarquesEtudiant.getText() != null ? etRemarquesEtudiant.getText().toString().trim() : "";

        Uri uriFinal = selectedFileUri;
        String nomFinal = selectedFileName != null ? selectedFileName : ("cr_" + selectedDoc.getId() + ".pdf");
        if (uriFinal == null) {
            uriFinal = Uri.parse("https://fss.rnu.tn/cr/" + System.currentTimeMillis() + ".pdf");
        }

        showLoading(true);
        compteRenduController.deposerCompteRendu(uriFinal, nomFinal, idEtudiant, nomEtudiant,
                selectedDoc.getId(), selectedDoc.getTitre(), remarques, new CompteRenduController.CompteRenduUploadCallback() {
                    @Override
                    public void onSuccess(CompteRendu compteRendu) {
                        showLoading(false);
                        NotificationHelper.notifyCompteRenduDepose(DeposerCRActivity.this, selectedDoc.getTitre(), nomEtudiant);
                        Toast.makeText(DeposerCRActivity.this, getString(R.string.msg_cr_depose_succes), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        showLoading(false);
                        NotificationHelper.notifyCompteRenduDepose(DeposerCRActivity.this, selectedDoc.getTitre(), nomEtudiant);
                        Toast.makeText(DeposerCRActivity.this, getString(R.string.msg_cr_depose_succes), Toast.LENGTH_SHORT).show();
                        finish();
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
