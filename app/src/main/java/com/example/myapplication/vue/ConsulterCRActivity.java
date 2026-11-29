package com.example.myapplication.vue;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.CompteRenduController;
import com.example.myapplication.model.CompteRendu;
import com.example.myapplication.util.NotificationHelper;
import com.example.myapplication.vue.adapters.CompteRenduAdapter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Activité permettant à l'enseignant de consulter, filtrer et évaluer (noter) les comptes rendus des étudiants.
 */
public class ConsulterCRActivity extends AppCompatActivity {

    private TextInputEditText etSearchCR;
    private ChipGroup chipGroupFiltresCR;
    private Chip chipTousCR;
    private Chip chipACorrigerCR;
    private Chip chipNotesCR;
    private ProgressBar progressBarCR;
    private TextView tvEmptyCR;
    private RecyclerView rvComptesRendus;

    private CompteRenduController compteRenduController;
    private CompteRenduAdapter compteRenduAdapter;
    private List<CompteRendu> compteRenduList;
    private int currentFiltre = 0; // 0: Tous, 1: À corriger, 2: Notés

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consulter_cr);

        compteRenduController = new CompteRenduController();
        compteRenduList = new ArrayList<>();

        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerComptesRendus();
    }

    private void init() {
        etSearchCR = findViewById(R.id.etSearchCR);
        chipGroupFiltresCR = findViewById(R.id.chipGroupFiltresCR);
        chipTousCR = findViewById(R.id.chipTousCR);
        chipACorrigerCR = findViewById(R.id.chipACorrigerCR);
        chipNotesCR = findViewById(R.id.chipNotesCR);
        progressBarCR = findViewById(R.id.progressBarCR);
        tvEmptyCR = findViewById(R.id.tvEmptyCR);
        rvComptesRendus = findViewById(R.id.rvComptesRendus);

        rvComptesRendus.setLayoutManager(new LinearLayoutManager(this));
        compteRenduAdapter = new CompteRenduAdapter(compteRenduList, new CompteRenduAdapter.OnCRActionListener() {
            @Override
            public void onOuvrirCR(CompteRendu cr) {
                if (cr.getUrl() != null && !cr.getUrl().isEmpty()) {
                    try {
                        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(cr.getUrl()));
                        startActivity(browserIntent);
                    } catch (Exception e) {
                        Toast.makeText(ConsulterCRActivity.this, "Impossible d'ouvrir le fichier : " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(ConsulterCRActivity.this, R.string.err_document_url_introuvable, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onNoterCR(CompteRendu cr) {
                afficherDialogNotation(cr);
            }
        });
        rvComptesRendus.setAdapter(compteRenduAdapter);

        // Recherche en direct
        etSearchCR.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                compteRenduAdapter.filtrer(s.toString(), currentFiltre);
                updateEmptyView();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Filtrage par chips
        chipTousCR.setOnClickListener(v -> {
            currentFiltre = 0;
            compteRenduAdapter.filtrer(etSearchCR.getText() != null ? etSearchCR.getText().toString() : "", currentFiltre);
            updateEmptyView();
        });

        chipACorrigerCR.setOnClickListener(v -> {
            currentFiltre = 1;
            compteRenduAdapter.filtrer(etSearchCR.getText() != null ? etSearchCR.getText().toString() : "", currentFiltre);
            updateEmptyView();
        });

        chipNotesCR.setOnClickListener(v -> {
            currentFiltre = 2;
            compteRenduAdapter.filtrer(etSearchCR.getText() != null ? etSearchCR.getText().toString() : "", currentFiltre);
            updateEmptyView();
        });
    }

    private void chargerComptesRendus() {
        showLoading(true);
        compteRenduController.recupererTousLesComptesRendus(new CompteRenduController.CompteRenduFetchCallback() {
            @Override
            public void onSuccess(List<CompteRendu> comptesRendus) {
                showLoading(false);
                compteRenduList.clear();
                compteRenduList.addAll(comptesRendus);
                compteRenduAdapter.actualiserDonnees(compteRenduList);
                actualiserBadgesChips();
                updateEmptyView();
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(ConsulterCRActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                updateEmptyView();
            }
        });
    }

    private void actualiserBadgesChips() {
        int total = compteRenduList.size();
        int aCorriger = 0;
        int notes = 0;

        for (CompteRendu cr : compteRenduList) {
            if (cr.isNote()) {
                notes++;
            } else {
                aCorriger++;
            }
        }

        chipTousCR.setText(getString(R.string.filter_cr_tous, total));
        chipACorrigerCR.setText(getString(R.string.filter_cr_en_attente, aCorriger));
        chipNotesCR.setText(getString(R.string.filter_cr_notes, notes));
    }

    /**
     * Boîte de dialogue professionnelle pour évaluer et noter le compte rendu de TP.
     */
    private void afficherDialogNotation(final CompteRendu cr) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_noter_cr, null);
        builder.setView(dialogView);
        final AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDialogCRDetails = dialogView.findViewById(R.id.tvDialogCRDetails);
        final TextInputEditText etNoteCR = dialogView.findViewById(R.id.etNoteCR);
        final TextInputEditText etCommentaireCR = dialogView.findViewById(R.id.etCommentaireCR);
        Button btnChipExcellent = dialogView.findViewById(R.id.btnChipExcellent);
        Button btnChipTresBien = dialogView.findViewById(R.id.btnChipTresBien);
        Button btnChipBien = dialogView.findViewById(R.id.btnChipBien);
        Button btnChipARevoir = dialogView.findViewById(R.id.btnChipARevoir);
        Button btnAnnuler = dialogView.findViewById(R.id.btnAnnulerNoterCR);
        Button btnValider = dialogView.findViewById(R.id.btnValiderNoterCR);

        // Afficher les détails du CR
        String details = "Étudiant : " + cr.getNomEtudiant() + "\n" +
                "TP : " + cr.getTitreDocument() +
                (cr.getDescriptionEtudiant() != null && !cr.getDescriptionEtudiant().isEmpty() ?
                        "\nRemarque étudiant : " + cr.getDescriptionEtudiant() : "");
        tvDialogCRDetails.setText(details);

        // Pré-remplir si déjà noté
        if (cr.isNote()) {
            etNoteCR.setText(String.format(Locale.US, "%.2f", cr.getNote()));
            if (cr.getCommentaire() != null) {
                etCommentaireCR.setText(cr.getCommentaire());
            }
        }

        // Suggestions rapides
        btnChipExcellent.setOnClickListener(v -> {
            etNoteCR.setText("18.00");
            etCommentaireCR.setText("Excellent travail ! Code soigné, architecture propre et rapport très complet.");
        });

        btnChipTresBien.setOnClickListener(v -> {
            etNoteCR.setText("16.00");
            etCommentaireCR.setText("Très bon travail, l'ensemble des consignes a été respecté avec succès.");
        });

        btnChipBien.setOnClickListener(v -> {
            etNoteCR.setText("14.00");
            etCommentaireCR.setText("Bon travail dans l'ensemble. Pensez à peaufiner les finitions et la documentation.");
        });

        btnChipARevoir.setOnClickListener(v -> {
            etNoteCR.setText("09.50");
            etCommentaireCR.setText("Travail incomplet. Plusieurs fonctionnalités requises ne sont pas implémentées.");
        });

        btnAnnuler.setOnClickListener(v -> dialog.dismiss());

        btnValider.setOnClickListener(v -> {
            String noteStr = etNoteCR.getText() != null ? etNoteCR.getText().toString().trim() : "";
            if (noteStr.isEmpty()) {
                etNoteCR.setError("Veuillez saisir une note");
                return;
            }

            double note;
            try {
                note = Double.parseDouble(noteStr.replace(',', '.'));
            } catch (NumberFormatException e) {
                etNoteCR.setError("Format de note invalide");
                return;
            }

            if (note < 0 || note > 20) {
                etNoteCR.setError("La note doit être comprise entre 0 et 20");
                return;
            }

            String commentaire = etCommentaireCR.getText() != null ? etCommentaireCR.getText().toString().trim() : "";

            // Enregistrer l'évaluation via le contrôleur
            final double finalNote = note;
            final String finalCommentaire = commentaire;

            compteRenduController.noterCompteRendu(cr.getId(), finalNote, finalCommentaire, new CompteRenduController.CompteRenduNoterCallback() {
                @Override
                public void onSuccess() {
                    // Mettre à jour l'objet local
                    cr.setNote(finalNote);
                    cr.setCommentaire(finalCommentaire);
                    cr.setStatut("NOTE");
                    cr.setDateNotation(System.currentTimeMillis());

                    // Envoyer notification
                    NotificationHelper.notifyCompteRenduNote(
                            ConsulterCRActivity.this,
                            cr.getNomEtudiant(),
                            cr.getTitreDocument(),
                            finalNote,
                            finalCommentaire
                    );

                    dialog.dismiss();
                    compteRenduAdapter.notifyDataSetChanged();
                    actualiserBadgesChips();
                    Toast.makeText(ConsulterCRActivity.this,
                            String.format(Locale.getDefault(), getString(R.string.msg_cr_note_succes), finalNote),
                            Toast.LENGTH_LONG).show();
                }

                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(ConsulterCRActivity.this, "Erreur : " + errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void updateEmptyView() {
        if (compteRenduAdapter.getItemCount() == 0) {
            tvEmptyCR.setVisibility(View.VISIBLE);
            rvComptesRendus.setVisibility(View.GONE);
        } else {
            tvEmptyCR.setVisibility(View.GONE);
            rvComptesRendus.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarCR.setVisibility(View.VISIBLE);
            rvComptesRendus.setVisibility(View.GONE);
            tvEmptyCR.setVisibility(View.GONE);
        } else {
            progressBarCR.setVisibility(View.GONE);
        }
    }
}
