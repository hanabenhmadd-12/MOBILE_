package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Document;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'affichage des documents pédagogiques (Cours et TPs),
 * avec distinction visuelle et bouton de remise directe de compte rendu pour les étudiants.
 */
public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<Document> documents;
    private final String userRole;
    private final OnDocumentActionListener listener;

    public interface OnDocumentActionListener {
        void onOuvrirDocument(Document document);
        void onDeposerCR(Document document);
    }

    public DocumentAdapter(List<Document> documents, String userRole, OnDocumentActionListener listener) {
        this.documents = documents;
        this.userRole = userRole != null ? userRole : "etudiant";
        this.listener = listener;
    }

    public DocumentAdapter(List<Document> documents, final DocumentAdapter.OnDocumentClickListener legacyListener) {
        this.documents = documents;
        this.userRole = "etudiant";
        this.listener = new OnDocumentActionListener() {
            @Override
            public void onOuvrirDocument(Document document) {
                if (legacyListener != null) legacyListener.onOuvrirDocument(document);
            }

            @Override
            public void onDeposerCR(Document document) {}
        };
    }

    public interface OnDocumentClickListener {
        void onOuvrirDocument(Document document);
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
        holder.bind(doc, userRole, listener);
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
        private final TextView tvDocumentDescription;
        private final TextView tvDocumentDateLimite;
        private final Button btnDeposerCRDirect;
        private final Button btnOuvrirDocument;

        public DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDocumentTitre = itemView.findViewById(R.id.tvDocumentTitre);
            tvDocumentType = itemView.findViewById(R.id.tvDocumentType);
            tvDocumentMatiereFiliere = itemView.findViewById(R.id.tvDocumentMatiereFiliere);
            tvDocumentEnseignant = itemView.findViewById(R.id.tvDocumentEnseignant);
            tvDocumentDate = itemView.findViewById(R.id.tvDocumentDate);
            tvDocumentDescription = itemView.findViewById(R.id.tvDocumentDescription);
            tvDocumentDateLimite = itemView.findViewById(R.id.tvDocumentDateLimite);
            btnDeposerCRDirect = itemView.findViewById(R.id.btnDeposerCRDirect);
            btnOuvrirDocument = itemView.findViewById(R.id.btnOuvrirDocument);
        }

        public void bind(final Document doc, final String userRole, final OnDocumentActionListener listener) {
            tvDocumentTitre.setText(doc.getTitre());
            tvDocumentType.setText(doc.getType());

            // Couleur distinctive selon Cours (Bleu) ou TP (Orange/Ambre)
            boolean isTP = "TP".equalsIgnoreCase(doc.getType());
            if (isTP) {
                tvDocumentType.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.badge_tp));
            } else {
                tvDocumentType.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.badge_cours));
            }

            tvDocumentMatiereFiliere.setText(itemView.getContext().getString(
                    R.string.label_matiere_filiere, doc.getMatiere(), doc.getFiliere()));

            String textEnseignant = itemView.getContext().getString(R.string.label_par, doc.getNomEnseignant());
            tvDocumentEnseignant.setText(textEnseignant);

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            String dateFormatted = sdf.format(new Date(doc.getDate()));
            String textDate = itemView.getContext().getString(R.string.label_date, dateFormatted);
            tvDocumentDate.setText(textDate);

            // Description / consignes
            if (doc.getDescription() != null && !doc.getDescription().trim().isEmpty()) {
                tvDocumentDescription.setVisibility(View.VISIBLE);
                tvDocumentDescription.setText(doc.getDescription().trim());
            } else {
                tvDocumentDescription.setVisibility(View.GONE);
            }

            // Date limite
            if (isTP && doc.getDateLimite() != null && !doc.getDateLimite().trim().isEmpty()) {
                tvDocumentDateLimite.setVisibility(View.VISIBLE);
                tvDocumentDateLimite.setText("Date limite : " + doc.getDateLimite().trim());
            } else {
                tvDocumentDateLimite.setVisibility(View.GONE);
            }

            // Bouton "Rendre mon TP" pour les étudiants
            if (isTP && "etudiant".equalsIgnoreCase(userRole)) {
                btnDeposerCRDirect.setVisibility(View.VISIBLE);
                btnDeposerCRDirect.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (listener != null) listener.onDeposerCR(doc);
                    }
                });
            } else {
                btnDeposerCRDirect.setVisibility(View.GONE);
            }

            // Bouton Ouvrir document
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
