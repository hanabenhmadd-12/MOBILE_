package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Document;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'affichage de la liste des documents (Cours et TPs).
 */
public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<Document> documents;
    private final OnDocumentClickListener listener;

    public interface OnDocumentClickListener {
        void onOuvrirDocument(Document document);
    }

    public DocumentAdapter(List<Document> documents, OnDocumentClickListener listener) {
        this.documents = documents;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        Document doc = documents.get(position);
        holder.bind(doc, listener);
    }

    @Override
    public int getItemCount() {
        return documents != null ? documents.size() : 0;
    }

    public static class DocumentViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvDocumentTitre;
        private final TextView tvDocumentType;
        private final TextView tvDocumentMatiereFiliere;
        private final TextView tvDocumentEnseignant;
        private final TextView tvDocumentDate;
        private final Button btnOuvrirDocument;

        public DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDocumentTitre = itemView.findViewById(R.id.tvDocumentTitre);
            tvDocumentType = itemView.findViewById(R.id.tvDocumentType);
            tvDocumentMatiereFiliere = itemView.findViewById(R.id.tvDocumentMatiereFiliere);
            tvDocumentEnseignant = itemView.findViewById(R.id.tvDocumentEnseignant);
            tvDocumentDate = itemView.findViewById(R.id.tvDocumentDate);
            btnOuvrirDocument = itemView.findViewById(R.id.btnOuvrirDocument);
        }

        public void bind(final Document doc, final OnDocumentClickListener listener) {
            tvDocumentTitre.setText(doc.getTitre());
            tvDocumentType.setText(doc.getType());

            tvDocumentMatiereFiliere.setText(itemView.getContext().getString(
                    R.string.label_matiere_filiere, doc.getMatiere(), doc.getFiliere()));

            String textEnseignant = itemView.getContext().getString(R.string.label_par, doc.getNomEnseignant());
            tvDocumentEnseignant.setText(textEnseignant);

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            String dateFormatted = sdf.format(new Date(doc.getDate()));
            String textDate = itemView.getContext().getString(R.string.label_date, dateFormatted);
            tvDocumentDate.setText(textDate);

            btnOuvrirDocument.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onOuvrirDocument(doc);
                    }
                }
            });
        }
    }
}
