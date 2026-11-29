package com.example.myapplication.vue;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.DocumentController;
import com.example.myapplication.model.Document;
import com.example.myapplication.vue.adapters.DocumentAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité affichant la liste des cours et TPs sous forme de RecyclerView avec filtrage.
 */
public class CoursActivity extends AppCompatActivity {

    private Spinner spFiltreType;
    private ProgressBar progressBarCours;
    private TextView tvEmptyDocuments;
    private RecyclerView rvDocuments;
    private com.google.android.material.button.MaterialButton btnPublierCoursHeader;

    private String userRole;
    private String userFiliere;
    private String idEnseignant;

    private DocumentController documentController;
    private DocumentAdapter documentAdapter;
    private List<Document> allDocumentsList;
    private List<Document> filteredDocumentsList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cours);

        documentController = new DocumentController();
        allDocumentsList = new ArrayList<>();
        filteredDocumentsList = new ArrayList<>();

        recupererIntentData();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerDocuments();
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            userRole = intent.getStringExtra("user_role");
            userFiliere = intent.getStringExtra("user_filiere");
            idEnseignant = intent.getStringExtra("id_enseignant");
        }
    }

    private void init() {
        spFiltreType = findViewById(R.id.spFiltreType);
        progressBarCours = findViewById(R.id.progressBarCours);
        tvEmptyDocuments = findViewById(R.id.tvEmptyDocuments);
        rvDocuments = findViewById(R.id.rvDocuments);

        rvDocuments.setLayoutManager(new LinearLayoutManager(this));
        documentAdapter = new DocumentAdapter(filteredDocumentsList, userRole, new DocumentAdapter.OnDocumentActionListener() {
            @Override
            public void onOuvrirDocument(Document document) {
                if (document.getUrl() != null && !document.getUrl().isEmpty()) {
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(document.getUrl()));
                    startActivity(browserIntent);
                } else {
                    Toast.makeText(CoursActivity.this, R.string.err_document_url_introuvable, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onDeposerCR(Document document) {
                Intent intent = new Intent(CoursActivity.this, DeposerCRActivity.class);
                intent.putExtra("preselected_document_id", document.getId());
                startActivity(intent);
            }
        });
        rvDocuments.setAdapter(documentAdapter);

        // Spinner des filtres (Tous, Cours, TP)
        ArrayAdapter<CharSequence> adapterFiltres = ArrayAdapter.createFromResource(
                this, R.array.array_filtres_doc, R.layout.spinner_item);
        adapterFiltres.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFiltreType.setAdapter(adapterFiltres);

        spFiltreType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                appliquerFiltre(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnPublierCoursHeader = findViewById(R.id.btnPublierCoursHeader);
        if ("enseignant".equals(userRole) && btnPublierCoursHeader != null) {
            btnPublierCoursHeader.setVisibility(View.VISIBLE);
            btnPublierCoursHeader.setOnClickListener(v -> {
                UiMotion.animatePress(btnPublierCoursHeader);
                Intent intent = new Intent(CoursActivity.this, PublierCoursActivity.class);
                intent.putExtra("id_enseignant", idEnseignant);
                startActivity(intent);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        chargerDocuments();
    }

    private void chargerDocuments() {
        showLoading(true);
        if ("enseignant".equals(userRole) && idEnseignant != null) {
            documentController.recupererDocumentsParEnseignant(idEnseignant, new DocumentController.DocumentFetchCallback() {
                @Override
                public void onSuccess(List<Document> documents) {
                    showLoading(false);
                    allDocumentsList.clear();
                    allDocumentsList.addAll(documents);
                    appliquerFiltre(spFiltreType.getSelectedItemPosition());
                }

                @Override
                public void onFailure(String errorMessage) {
                    showLoading(false);
                    Toast.makeText(CoursActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    updateEmptyView();
                }
            });
        } else if (userFiliere != null) {
            documentController.recupererDocumentsParFiliere(userFiliere, new DocumentController.DocumentFetchCallback() {
                @Override
                public void onSuccess(List<Document> documents) {
                    showLoading(false);
                    allDocumentsList.clear();
                    allDocumentsList.addAll(documents);
                    appliquerFiltre(spFiltreType.getSelectedItemPosition());
                }

                @Override
                public void onFailure(String errorMessage) {
                    showLoading(false);
                    Toast.makeText(CoursActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    updateEmptyView();
                }
            });
        } else {
            showLoading(false);
            updateEmptyView();
        }
    }

    private void appliquerFiltre(int filtrePosition) {
        filteredDocumentsList.clear();
        if (filtrePosition == 0) { // Tous
            filteredDocumentsList.addAll(allDocumentsList);
        } else if (filtrePosition == 1) { // Cours
            for (Document doc : allDocumentsList) {
                if ("Cours".equalsIgnoreCase(doc.getType())) {
                    filteredDocumentsList.add(doc);
                }
            }
        } else if (filtrePosition == 2) { // TP
            for (Document doc : allDocumentsList) {
                if ("TP".equalsIgnoreCase(doc.getType())) {
                    filteredDocumentsList.add(doc);
                }
            }
        }
        documentAdapter.notifyDataSetChanged();
        updateEmptyView();
    }

    private void updateEmptyView() {
        if (filteredDocumentsList.isEmpty()) {
            tvEmptyDocuments.setVisibility(View.VISIBLE);
            rvDocuments.setVisibility(View.GONE);
        } else {
            tvEmptyDocuments.setVisibility(View.GONE);
            rvDocuments.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarCours.setVisibility(View.VISIBLE);
            rvDocuments.setVisibility(View.GONE);
            tvEmptyDocuments.setVisibility(View.GONE);
        } else {
            progressBarCours.setVisibility(View.GONE);
        }
    }
}
