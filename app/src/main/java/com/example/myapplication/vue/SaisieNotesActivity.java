package com.example.myapplication.vue;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.NoteController;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Note;
import com.example.myapplication.vue.adapters.StudentNoteAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activité permettant à l'enseignant de saisir et mettre à jour les notes des étudiants d'une filière.
 */
public class SaisieNotesActivity extends AppCompatActivity {

    private Spinner spFiliereNotes;
    private Spinner spMatiereNotes;
    private Button btnChargerEtudiants;
    private ProgressBar progressBarNotes;
    private TextView tvEmptyEtudiantsNotes;
    private RecyclerView rvSaisieNotes;

    private String idEnseignant;
    private List<String> filieresEnseignant;
    private List<String> matieresEnseignant;

    private NoteController noteController;
    private StudentNoteAdapter studentNoteAdapter;
    private List<Etudiant> etudiantsList;
    private Map<String, Double> existingNotesMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saisie_notes);

        noteController = new NoteController();
        etudiantsList = new ArrayList<>();
        existingNotesMap = new HashMap<>();

        recupererIntentData();
        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
    }

    private void recupererIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            idEnseignant = intent.getStringExtra("id_enseignant");
            filieresEnseignant = intent.getStringArrayListExtra("filieres_enseignant");
            matieresEnseignant = intent.getStringArrayListExtra("matieres_enseignant");
        }
        if (idEnseignant == null && com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
            idEnseignant = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        if (filieresEnseignant == null) filieresEnseignant = new ArrayList<>();
        if (matieresEnseignant == null) matieresEnseignant = new ArrayList<>();
    }

    private void init() {
        spFiliereNotes = findViewById(R.id.spFiliereNotes);
        spMatiereNotes = findViewById(R.id.spMatiereNotes);
        btnChargerEtudiants = findViewById(R.id.btnChargerEtudiants);
        progressBarNotes = findViewById(R.id.progressBarNotes);
        tvEmptyEtudiantsNotes = findViewById(R.id.tvEmptyEtudiantsNotes);
        rvSaisieNotes = findViewById(R.id.rvSaisieNotes);

        rvSaisieNotes.setLayoutManager(new LinearLayoutManager(this));

        // Remplissage des Spinners
        if (filieresEnseignant.isEmpty()) {
            String[] filieresGlobales = getResources().getStringArray(R.array.array_filieres);
            for (String f : filieresGlobales) filieresEnseignant.add(f);
        }
        ArrayAdapter<String> adapterFilieres = new ArrayAdapter<>(this, R.layout.spinner_item, filieresEnseignant);
        adapterFilieres.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFiliereNotes.setAdapter(adapterFilieres);

        if (matieresEnseignant.isEmpty()) {
            String[] matieresGlobales = getResources().getStringArray(R.array.array_matieres);
            for (String m : matieresGlobales) matieresEnseignant.add(m);
            List<String> customList = com.example.myapplication.data.LocalDatabaseHelper.getInstance(this).getCustomMatieres();
            for (String cm : customList) {
                if (!matieresEnseignant.contains(cm)) matieresEnseignant.add(cm);
            }
        }
        ArrayAdapter<String> adapterMatieres = new ArrayAdapter<>(this, R.layout.spinner_item, matieresEnseignant);
        adapterMatieres.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spMatiereNotes.setAdapter(adapterMatieres);

        btnChargerEtudiants.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UiMotion.animatePress(btnChargerEtudiants);
                chargerListeEtudiantsEtNotes();
            }
        });
    }

    private void chargerListeEtudiantsEtNotes() {
        final String filiereSelected = spFiliereNotes.getSelectedItem().toString();
        final String matiereSelected = spMatiereNotes.getSelectedItem().toString();

        showLoading(true);

        noteController.recupererEtudiantsParFiliere(filiereSelected, new NoteController.EtudiantsFetchCallback() {
            @Override
            public void onSuccess(final List<Etudiant> etudiants) {
                noteController.recupererNotesParMatiereEtFiliere(matiereSelected, filiereSelected, new NoteController.NoteFetchCallback() {
                    @Override
                    public void onSuccess(List<Note> notes) {
                        showLoading(false);
                        etudiantsList.clear();
                        etudiantsList.addAll(etudiants);

                        existingNotesMap.clear();
                        for (Note n : notes) {
                            existingNotesMap.put(n.getIdEtudiant(), n.getValeur());
                        }

                        afficherListe();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        showLoading(false);
                        Toast.makeText(SaisieNotesActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(SaisieNotesActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void afficherListe() {
        studentNoteAdapter = new StudentNoteAdapter(etudiantsList, existingNotesMap, new StudentNoteAdapter.OnSaveNoteListener() {
            @Override
            public void onSaveNote(Etudiant etudiant, double valeurNote) {
                enregistrerNote(etudiant, valeurNote);
            }
        });
        rvSaisieNotes.setAdapter(studentNoteAdapter);
        updateEmptyView();
    }

    private void enregistrerNote(final Etudiant etudiant, final double valeurNote) {
        final String filiereSelected = spFiliereNotes.getSelectedItem().toString();
        final String matiereSelected = spMatiereNotes.getSelectedItem().toString();

        Note note = new Note("note_" + System.currentTimeMillis(), etudiant.getUid(), etudiant.getNom(), matiereSelected, filiereSelected, valeurNote, idEnseignant, System.currentTimeMillis());

        showLoading(true);
        noteController.enregistrerOuMettreAJourNote(note, new NoteController.NoteSaveCallback() {
            @Override
            public void onSuccess() {
                showLoading(false);
                existingNotesMap.put(etudiant.getUid(), valeurNote);
                com.example.myapplication.util.NotificationHelper.notifyNoteEnregistree(SaisieNotesActivity.this, etudiant.getNom(), matiereSelected, valeurNote);
                String msgSuccess = getString(R.string.msg_note_enregistree, etudiant.getNom());
                Toast.makeText(SaisieNotesActivity.this, msgSuccess, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String errorMessage) {
                // Sauvegarde locale de secours
                com.example.myapplication.data.LocalDatabaseHelper.getInstance(SaisieNotesActivity.this).saveNote(note);
                showLoading(false);
                existingNotesMap.put(etudiant.getUid(), valeurNote);
                com.example.myapplication.util.NotificationHelper.notifyNoteEnregistree(SaisieNotesActivity.this, etudiant.getNom(), matiereSelected, valeurNote);
                String msgSuccess = getString(R.string.msg_note_enregistree, etudiant.getNom());
                Toast.makeText(SaisieNotesActivity.this, msgSuccess + " (Mode local)", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateEmptyView() {
        if (etudiantsList.isEmpty()) {
            tvEmptyEtudiantsNotes.setVisibility(View.VISIBLE);
            rvSaisieNotes.setVisibility(View.GONE);
        } else {
            tvEmptyEtudiantsNotes.setVisibility(View.GONE);
            rvSaisieNotes.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarNotes.setVisibility(View.VISIBLE);
            rvSaisieNotes.setVisibility(View.GONE);
            tvEmptyEtudiantsNotes.setVisibility(View.GONE);
        } else {
            progressBarNotes.setVisibility(View.GONE);
        }
    }
}