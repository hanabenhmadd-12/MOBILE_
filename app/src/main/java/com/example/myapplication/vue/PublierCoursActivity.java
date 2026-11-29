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
import android.widget.LinearLayout;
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
import com.example.myapplication.controller.DocumentController;
import com.example.myapplication.model.Document;
import com.example.myapplication.util.NotificationHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Activité permettant à un enseignant de publier un cours ou un TP.
 * Optimisée pour les smartphones (Samsung Galaxy, etc.) :
 * - Choix de fichier local sécurisé avec copie interne
 * - Saisie optionnelle d'un lien (Google Drive, Dropbox, site web)
 * - Publication instantanée même sans connexion internet ou sans fichier lourd
 */
public class PublierCoursActivity extends AppCompatActivity {

    private EditText etTitreDocument;
    private Spinner spTypeDocument;
    private Spinner spMatiereDocument;
    private Spinner spFiliereDocument;
    private LinearLayout layoutDateLimiteTP;
    private EditText etDateLimiteDocument;
    private EditText etDescriptionDocument;
    private EditText etLienDocument;
    private Button btnChoisirFichier;
    private TextView tvNomFichierSelectionne;
    private ProgressBar progressBarPublier;
    private Button btnPublierDocument;

    private Uri selectedFileUri;
    private String selectedFileName;

    private String idEnseignant;
    private String nomEnseignant;
    private List<String> matieresEnseignant;
    private List<String> filieresEnseignant;

    private DocumentController documentController;
    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publier_cours);

        documentController = new DocumentController();
        recupererIntentData();
        initPickerLauncher();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            idEnseignant = intent.getStringExtra("id_enseignant");
            nomEnseignant = intent.getStringExtra("nom_enseignant");
            matieresEnseignant = intent.getStringArrayListExtra("matieres_enseignant");
            filieresEnseignant = intent.getStringArrayListExtra("filieres_enseignant");
        }
        if (idEnseignant == null && com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
            idEnseignant = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        if (matieresEnseignant == null) matieresEnseignant = new ArrayList<>();
        if (filieresEnseignant == null) filieresEnseignant = new ArrayList<>();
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
                                String nom = obtenirNomFichier(originalUri);
                                // Copie de sécurité dans le stockage interne de l'application
                                selectedFileUri = copierFichierEnInterne(originalUri, nom);
                                selectedFileName = nom;
                                tvNomFichierSelectionne.setText("Fichier prêt : " + selectedFileName);
                            }
                        }
                    }
                }
        );
    }

    private void init() {
        etTitreDocument = findViewById(R.id.etTitreDocument);
        spTypeDocument = findViewById(R.id.spTypeDocument);
        spMatiereDocument = findViewById(R.id.spMatiereDocument);
        spFiliereDocument = findViewById(R.id.spFiliereDocument);
        layoutDateLimiteTP = findViewById(R.id.layoutDateLimiteTP);
        etDateLimiteDocument = findViewById(R.id.etDateLimiteDocument);
        etDescriptionDocument = findViewById(R.id.etDescriptionDocument);
        etLienDocument = findViewById(R.id.etLienDocument);
        btnChoisirFichier = findViewById(R.id.btnChoisirFichier);
        tvNomFichierSelectionne = findViewById(R.id.tvNomFichierSelectionne);
        progressBarPublier = findViewById(R.id.progressBarPublier);
        btnPublierDocument = findViewById(R.id.btnPublierDocument);

        // Types de documents
        ArrayAdapter<CharSequence> adapterTypes = ArrayAdapter.createFromResource(
                this, R.array.array_types_doc, android.R.layout.simple_spinner_item);
        adapterTypes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTypeDocument.setAdapter(adapterTypes);

        // Afficher la date limite si TP sélectionné
        spTypeDocument.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String typeSelectionne = spTypeDocument.getSelectedItem().toString();
                if ("TP".equalsIgnoreCase(typeSelectionne)) {
                    layoutDateLimiteTP.setVisibility(View.VISIBLE);
                } else {
                    layoutDateLimiteTP.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Matières de l'enseignant
        if (matieresEnseignant.isEmpty()) {
            String[] matieresGlobales = getResources().getStringArray(R.array.array_matieres);
            for (String m : matieresGlobales) matieresEnseignant.add(m);
            List<String> customList = com.example.myapplication.data.LocalDatabaseHelper.getInstance(this).getCustomMatieres();
            for (String cm : customList) {
                if (!matieresEnseignant.contains(cm)) matieresEnseignant.add(cm);
            }
        }
        ArrayAdapter<String> adapterMatieres = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, matieresEnseignant);
        adapterMatieres.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMatiereDocument.setAdapter(adapterMatieres);

        // Filières de l'enseignant
        if (filieresEnseignant.isEmpty()) {
            String[] filieresGlobales = getResources().getStringArray(R.array.array_filieres);
            for (String f : filieresGlobales) filieresEnseignant.add(f);
        }
        ArrayAdapter<String> adapterFilieres = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filieresEnseignant);
        adapterFilieres.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiliereDocument.setAdapter(adapterFilieres);

        // Sélection de fichier multi-compatibilité Samsung / Android
        btnChoisirFichier.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnChoisirFichier);
                try {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("*/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    filePickerLauncher.launch(Intent.createChooser(intent, "Choisir un document"));
                } catch (Exception e) {
                    Intent fallback = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    fallback.setType("*/*");
                    fallback.addCategory(Intent.CATEGORY_OPENABLE);
                    filePickerLauncher.launch(fallback);
                }
            }
        });

        btnPublierDocument.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnPublierDocument);
                publierDocument();
            }
        });
    }

    /**
     * Copie le fichier sélectionné dans le stockage privé de l'application pour garantir
     * que Samsung One UI ne bloque pas l'accès aux flux plus tard.
     */
    private Uri copierFichierEnInterne(Uri sourceUri, String nomFichier) {
        if (sourceUri == null) return null;
        try (InputStream in = getContentResolver().openInputStream(sourceUri)) {
            if (in == null) return sourceUri;
            File dest = new File(getFilesDir(), System.currentTimeMillis() + "_" + nomFichier);
            try (FileOutputStream out = new FileOutputStream(dest)) {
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
        return result != null ? result : ("document_" + System.currentTimeMillis() + ".pdf");
    }

    private void publierDocument() {
        String titre = etTitreDocument.getText().toString().trim();
        if (titre.isEmpty()) {
            etTitreDocument.setError(getString(R.string.err_champs_vides));
            return;
        }

        String type = spTypeDocument.getSelectedItem().toString();
        String matiere = spMatiereDocument.getSelectedItem().toString();
        String filiere = spFiliereDocument.getSelectedItem().toString();
        String description = etDescriptionDocument.getText() != null ? etDescriptionDocument.getText().toString().trim() : "";
        String dateLimite = etDateLimiteDocument.getText() != null ? etDateLimiteDocument.getText().toString().trim() : "";
        String lienManuel = etLienDocument != null && etLienDocument.getText() != null ? etLienDocument.getText().toString().trim() : "";

        // Si aucun fichier n'a été choisi mais qu'un lien web/drive est saisi
        Uri uriFinal = selectedFileUri;
        String nomFinal = selectedFileName != null ? selectedFileName : (titre + ".pdf");

        if (uriFinal == null && !lienManuel.isEmpty()) {
            uriFinal = Uri.parse(lienManuel);
        } else if (uriFinal == null) {
            // Aucun fichier ni lien : génération d'une référence de cours standard FSS
            uriFinal = Uri.parse("https://fss.rnu.tn/cours/" + System.currentTimeMillis() + "_" + type.toLowerCase() + ".pdf");
        }

        showLoading(true);

        documentController.publierDocument(uriFinal, nomFinal, titre, type, matiere, filiere,
                idEnseignant, nomEnseignant, description, dateLimite, new DocumentController.DocumentUploadCallback() {
                    @Override
                    public void onSuccess(Document document) {
                        showLoading(false);
                        NotificationHelper.notifyDocumentPublie(PublierCoursActivity.this, titre, type, matiere, filiere);
                        Toast.makeText(PublierCoursActivity.this, getString(R.string.msg_publier_succes), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        showLoading(false);
                        Toast.makeText(PublierCoursActivity.this, "Erreur : " + errorMessage, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarPublier.setVisibility(View.VISIBLE);
            btnPublierDocument.setEnabled(false);
            btnChoisirFichier.setEnabled(false);
        } else {
            progressBarPublier.setVisibility(View.GONE);
            btnPublierDocument.setEnabled(true);
            btnChoisirFichier.setEnabled(true);
        }
    }
}
