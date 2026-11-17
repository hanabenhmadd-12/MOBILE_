package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.AuthController;
import com.example.myapplication.controller.NoteController;
import com.example.myapplication.model.Note;
import com.example.myapplication.model.Utilisateur;
import com.example.myapplication.vue.adapters.NoteAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité d'affichage des notes et de la moyenne générale pour l'étudiant.
 */
public class NotesActivity extends AppCompatActivity {

    private TextView tvTitleMesNotes;
    private TextView tvMoyenneGenerale;
    private ProgressBar progressBarNotesEtudiant;
    private TextView tvEmptyNotesEtudiant;
    private RecyclerView rvNotesEtudiant;

    private String idEtudiant;

    private NoteController noteController;
    private AuthController authController;
    private NoteAdapter noteAdapter;
    private List<Note> notesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        noteController = new NoteController();
        authController = new AuthController();
        notesList = new ArrayList<>();

        recupererIntentData();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerNotes();
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("id_etudiant")) {
            idEtudiant = intent.getStringExtra("id_etudiant");
        }
    }

    private void init() {
        tvTitleMesNotes = findViewById(R.id.tvTitleMesNotes);
        tvMoyenneGenerale = findViewById(R.id.tvMoyenneGenerale);
        progressBarNotesEtudiant = findViewById(R.id.progressBarNotesEtudiant);
        tvEmptyNotesEtudiant = findViewById(R.id.tvEmptyNotesEtudiant);
        rvNotesEtudiant = findViewById(R.id.rvNotesEtudiant);

        rvNotesEtudiant.setLayoutManager(new LinearLayoutManager(this));
        noteAdapter = new NoteAdapter(notesList);
        rvNotesEtudiant.setAdapter(noteAdapter);
    }

    private void chargerNotes() {
        showLoading(true);
        if (idEtudiant != null) {
            recupererNotesEtudiant(idEtudiant);
        } else {
            // Récupérer depuis l'utilisateur actuellement connecté
            authController.verifierUtilisateurConnecte(new AuthController.AuthCallback() {
                @Override
                public void onSuccess(Utilisateur utilisateur) {
                    if (utilisateur != null) {
                        idEtudiant = utilisateur.getUid();
                        recupererNotesEtudiant(idEtudiant);
                    } else {
                        showLoading(false);
                        updateEmptyView();
                    }
                }

                @Override
                public void onFailure(String message) {
                    showLoading(false);
                    updateEmptyView();
                }
            });
        }
    }

    private void recupererNotesEtudiant(String uid) {
        noteController.recupererNotesParEtudiant(uid, new NoteController.NoteFetchCallback() {
            @Override
            public void onSuccess(List<Note> notes) {
                showLoading(false);
                notesList.clear();
                notesList.addAll(notes);
                noteAdapter.notifyDataSetChanged();

                calculerEtAfficherMoyenne();
                updateEmptyView();
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(NotesActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void calculerEtAfficherMoyenne() {
        if (notesList.isEmpty()) {
            tvMoyenneGenerale.setVisibility(View.GONE);
            return;
        }

        double somme = 0;
        for (Note n : notesList) {
            somme += n.getValeur();
        }
        double moyenne = somme / notesList.size();

        tvMoyenneGenerale.setVisibility(View.VISIBLE);
        tvMoyenneGenerale.setText(getString(R.string.label_moyenne_generale, moyenne));
    }

    private void updateEmptyView() {
        if (notesList.isEmpty()) {
            tvEmptyNotesEtudiant.setVisibility(View.VISIBLE);
            rvNotesEtudiant.setVisibility(View.GONE);
            tvMoyenneGenerale.setVisibility(View.GONE);
        } else {
            tvEmptyNotesEtudiant.setVisibility(View.GONE);
            rvNotesEtudiant.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarNotesEtudiant.setVisibility(View.VISIBLE);
            rvNotesEtudiant.setVisibility(View.GONE);
            tvEmptyNotesEtudiant.setVisibility(View.GONE);
        } else {
            progressBarNotesEtudiant.setVisibility(View.GONE);
        }
    }
}