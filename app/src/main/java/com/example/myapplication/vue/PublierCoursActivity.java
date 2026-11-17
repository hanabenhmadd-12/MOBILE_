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
import com.example.myapplication.controller.DocumentController;
import com.example.myapplication.model.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité permettant à un enseignant de sélectionner un fichier et de publier un cours ou TP.
 */
public class PublierCoursActivity extends AppCompatActivity {

    private EditText etTitreDocument;
    private Spinner spTypeDocument;
    private Spinner spMatiereDocument;
    private Spinner spFiliereDocument;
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
                            selectedFileUri = result.getData().getData();
                            if (selectedFileUri != null) {
                                selectedFileName = obtenirNomFichier(selectedFileUri);
                                tvNomFichierSelectionne.setText(selectedFileName);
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
        btnChoisirFichier = findViewById(R.id.btnChoisirFichier);
        tvNomFichierSelectionne = findViewById(R.id.tvNomFichierSelectionne);
        progressBarPublier = findViewById(R.id.progressBarPublier);
        btnPublierDocument = findViewById(R.id.btnPublierDocument);

        // Types de documents
        ArrayAdapter<CharSequence> adapterTypes = ArrayAdapter.createFromResource(
                this, R.array.array_types_doc, android.R.layout.simple_spinner_item);
        adapterTypes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTypeDocument.setAdapter(adapterTypes);

        // Matières de l'enseignant (ou liste globale + matières en base de données si vide)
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

        // Filières de l'enseignant (ou liste globale si vide)
        if (filieresEnseignant.isEmpty()) {
            String[] filieresGlobales = getResources().getStringArray(R.array.array_filieres);
            for (String f : filieresGlobales) filieresEnseignant.add(f);
        }
        ArrayAdapter<String> adapterFilieres = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filieresEnseignant);
        adapterFilieres.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiliereDocument.setAdapter(adapterFilieres);

        btnChoisirFichier.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnChoisirFichier);
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                filePickerLauncher.launch(intent);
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
        return result != null ? result : getString(R.string.fallback_document_file);
    }

    private void publierDocument() {
        String titre = etTitreDocument.getText().toString().trim();
        if (titre.isEmpty()) {
            Toast.makeText(this, getString(R.string.err_champs_vides), Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedFileUri == null) {
            Toast.makeText(this, getString(R.string.err_fichier_requis), Toast.LENGTH_SHORT).show();
            return;
        }

        String type = spTypeDocument.getSelectedItem().toString();
        String matiere = spMatiereDocument.getSelectedItem().toString();
        String filiere = spFiliereDocument.getSelectedItem().toString();

        showLoading(true);

        documentController.publierDocument(selectedFileUri, selectedFileName, titre, type, matiere, filiere,
                idEnseignant, nomEnseignant, new DocumentController.DocumentUploadCallback() {
                    @Override
                    public void onSuccess(Document document) {
                        showLoading(false);
                        Toast.makeText(PublierCoursActivity.this, getString(R.string.msg_publier_succes), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        showLoading(false);
                        Toast.makeText(PublierCoursActivity.this, errorMessage, Toast.LENGTH_LONG).show();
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
