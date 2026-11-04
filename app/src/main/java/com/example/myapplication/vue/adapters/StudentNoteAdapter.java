package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Etudiant;

import java.util.List;
import java.util.Map;

/**
 * Adapter RecyclerView permettant à l'enseignant de saisir la note de chaque étudiant.
 */
public class StudentNoteAdapter extends RecyclerView.Adapter<StudentNoteAdapter.StudentNoteViewHolder> {

    private final List<Etudiant> etudiants;
    private final Map<String, Double> existingNotesMap;
    private final OnSaveNoteListener listener;

    public interface OnSaveNoteListener {
        void onSaveNote(Etudiant etudiant, double valeurNote);
    }

    public StudentNoteAdapter(List<Etudiant> etudiants, Map<String, Double> existingNotesMap, OnSaveNoteListener listener) {
        this.etudiants = etudiants;
        this.existingNotesMap = existingNotesMap;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StudentNoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_note_input, parent, false);
        return new StudentNoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentNoteViewHolder holder, int position) {
        Etudiant etudiant = etudiants.get(position);
        Double noteExistante = existingNotesMap.get(etudiant.getUid());
        holder.bind(etudiant, noteExistante, listener);
    }

    @Override
    public int getItemCount() {
        return etudiants != null ? etudiants.size() : 0;
    }

    public static class StudentNoteViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvNomEtudiantNote;
        private final EditText etValeurNote;
        private final Button btnEnregistrerNoteItem;

        public StudentNoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNomEtudiantNote = itemView.findViewById(R.id.tvNomEtudiantNote);
            etValeurNote = itemView.findViewById(R.id.etValeurNote);
            btnEnregistrerNoteItem = itemView.findViewById(R.id.btnEnregistrerNoteItem);
        }

        public void bind(final Etudiant etudiant, Double noteExistante, final OnSaveNoteListener listener) {
            tvNomEtudiantNote.setText(etudiant.getNom());

            if (noteExistante != null) {
                etValeurNote.setText(String.valueOf(noteExistante));
            } else {
                etValeurNote.setText("");
            }

            btnEnregistrerNoteItem.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String saisie = etValeurNote.getText().toString().trim();
                    if (saisie.isEmpty()) {
                        Toast.makeText(itemView.getContext(), itemView.getContext().getString(R.string.err_note_invalide), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        double noteVal = Double.parseDouble(saisie);
                        if (noteVal < 0 || noteVal > 20) {
                            Toast.makeText(itemView.getContext(), itemView.getContext().getString(R.string.err_note_invalide), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (listener != null) {
                            listener.onSaveNote(etudiant, noteVal);
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(itemView.getContext(), itemView.getContext().getString(R.string.err_note_invalide), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
    }
}