package com.example.myapplication.vue.adapters;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Note;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'affichage des notes et des mentions colorées pour l'étudiant.
 */
public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private final List<Note> notes;

    public NoteAdapter(List<Note> notes) {
        this.notes = notes;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.bind(note);
    }

    @Override
    public int getItemCount() {
        return notes != null ? notes.size() : 0;
    }

    public static class NoteViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvNoteMatiere;
        private final TextView tvNoteFiliereDate;
        private final TextView tvNoteValeur;
        private final TextView tvNoteMention;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNoteMatiere = itemView.findViewById(R.id.tvNoteMatiere);
            tvNoteFiliereDate = itemView.findViewById(R.id.tvNoteFiliereDate);
            tvNoteValeur = itemView.findViewById(R.id.tvNoteValeur);
            tvNoteMention = itemView.findViewById(R.id.tvNoteMention);
        }

        public void bind(Note note) {
            Context context = itemView.getContext();

            tvNoteMatiere.setText(note.getMatiere());

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            String dateStr = sdf.format(new Date(note.getDate()));
            String infoSub = note.getFiliere() + " • " + dateStr;
            tvNoteFiliereDate.setText(infoSub);

            String valeurStr = String.format(Locale.getDefault(), "%.2f / 20", note.getValeur());
            tvNoteValeur.setText(valeurStr);

            // Calcul de la mention et de la couleur
            double v = note.getValeur();
            String mention;
            int colorRes;

            if (v < 10) {
                mention = context.getString(R.string.mention_ajourne);
                colorRes = R.color.mention_ajourne;
            } else if (v < 12) {
                mention = context.getString(R.string.mention_passable);
                colorRes = R.color.mention_passable;
            } else if (v < 14) {
                mention = context.getString(R.string.mention_assez_bien);
                colorRes = R.color.mention_assez_bien;
            } else if (v < 16) {
                mention = context.getString(R.string.mention_bien);
                colorRes = R.color.mention_bien;
            } else {
                mention = context.getString(R.string.mention_tres_bien);
                colorRes = R.color.mention_tres_bien;
            }

            tvNoteMention.setText(mention);

            // Appliquer la couleur dynamique au fond du badge
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setCornerRadius(16f);
            drawable.setColor(ContextCompat.getColor(context, colorRes));
            tvNoteMention.setBackground(drawable);
        }
    }
}