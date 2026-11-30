package com.example.myapplication.vue.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.CompteRendu;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'affichage, le filtrage et la notation des comptes rendus de TP remis.
 */
public class CompteRenduAdapter extends RecyclerView.Adapter<CompteRenduAdapter.CompteRenduViewHolder> {

    private final List<CompteRendu> tousLesComptesRendus;
    private final List<CompteRendu> comptesRendusFiltres;
    private final OnCRActionListener listener;

    public interface OnCRActionListener {
        void onOuvrirCR(CompteRendu cr);
        void onNoterCR(CompteRendu cr);
    }

    public CompteRenduAdapter(List<CompteRendu> comptesRendus, OnCRActionListener listener) {
        this.tousLesComptesRendus = comptesRendus != null ? comptesRendus : new ArrayList<CompteRendu>();
        this.comptesRendusFiltres = new ArrayList<>(this.tousLesComptesRendus);
        this.listener = listener;
    }

    public void actualiserDonnees(List<CompteRendu> nouveauxComptesRendus) {
        // Copie défensive : la liste reçue peut être la même instance que tousLesComptesRendus
        List<CompteRendu> copie = nouveauxComptesRendus != null
                ? new java.util.ArrayList<>(nouveauxComptesRendus) : new java.util.ArrayList<>();
        tousLesComptesRendus.clear();
        tousLesComptesRendus.addAll(copie);
        comptesRendusFiltres.clear();
        comptesRendusFiltres.addAll(tousLesComptesRendus);
        notifyDataSetChanged();
    }

    public void filtrer(String query, int filtreType) {
        comptesRendusFiltres.clear();
        String q = query != null ? query.trim().toLowerCase() : "";

        for (CompteRendu cr : tousLesComptesRendus) {
            boolean matchesFiltre = true;
            if (filtreType == 1) { // À corriger / En attente
                matchesFiltre = !cr.isNote();
            } else if (filtreType == 2) { // Déjà notés
                matchesFiltre = cr.isNote();
            }

            boolean matchesQuery = true;
            if (!q.isEmpty()) {
                String etudiant = cr.getNomEtudiant() != null ? cr.getNomEtudiant().toLowerCase() : "";
                String docTitre = cr.getTitreDocument() != null ? cr.getTitreDocument().toLowerCase() : "";
                String matiere = cr.getMatiere() != null ? cr.getMatiere().toLowerCase() : "";
                matchesQuery = etudiant.contains(q) || docTitre.contains(q) || matiere.contains(q);
            }

            if (matchesFiltre && matchesQuery) {
                comptesRendusFiltres.add(cr);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CompteRenduViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_compte_rendu, parent, false);
        return new CompteRenduViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CompteRenduViewHolder holder, int position) {
        CompteRendu cr = comptesRendusFiltres.get(position);
        holder.bind(cr, listener);
    }

    @Override
    public int getItemCount() {
        return comptesRendusFiltres.size();
    }

    public static class CompteRenduViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvCRDocumentTitre;
        private final TextView tvCRStatutBadge;
        private final TextView tvCREtudiantNom;
        private final TextView tvCRDate;
        private final LinearLayout layoutCRRemarqueEtudiant;
        private final TextView tvCRRemarqueEtudiant;
        private final LinearLayout layoutCRCommentaireProf;
        private final TextView tvCRNoteAffichee;
        private final TextView tvCRCommentaireProf;
        private final Button btnOuvrirCR;
        private final Button btnNoterCR;

        public CompteRenduViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCRDocumentTitre = itemView.findViewById(R.id.tvCRDocumentTitre);
            tvCRStatutBadge = itemView.findViewById(R.id.tvCRStatutBadge);
            tvCREtudiantNom = itemView.findViewById(R.id.tvCREtudiantNom);
            tvCRDate = itemView.findViewById(R.id.tvCRDate);
            layoutCRRemarqueEtudiant = itemView.findViewById(R.id.layoutCRRemarqueEtudiant);
            tvCRRemarqueEtudiant = itemView.findViewById(R.id.tvCRRemarqueEtudiant);
            layoutCRCommentaireProf = itemView.findViewById(R.id.layoutCRCommentaireProf);
            tvCRNoteAffichee = itemView.findViewById(R.id.tvCRNoteAffichee);
            tvCRCommentaireProf = itemView.findViewById(R.id.tvCRCommentaireProf);
            btnOuvrirCR = itemView.findViewById(R.id.btnOuvrirCR);
            btnNoterCR = itemView.findViewById(R.id.btnNoterCR);
        }

        public void bind(final CompteRendu cr, final OnCRActionListener listener) {
            tvCRDocumentTitre.setText(cr.getTitreDocument());
            tvCREtudiantNom.setText(cr.getNomEtudiant());

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy à HH:mm", Locale.getDefault());
            String dateFormatted = sdf.format(new Date(cr.getDate()));
            tvCRDate.setText("Soumis le " + dateFormatted);

            // Statut de notation
            if (cr.isNote()) {
                tvCRStatutBadge.setText(String.format(Locale.getDefault(), "Noté : %.2f/20", cr.getNote()));
                tvCRStatutBadge.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.success));
                btnNoterCR.setText("Modifier la note");

                // Affichage du bloc note & commentaire prof
                layoutCRCommentaireProf.setVisibility(View.VISIBLE);
                tvCRNoteAffichee.setText(String.format(Locale.getDefault(), "Évaluation attribuée : %.2f / 20", cr.getNote()));
                if (cr.getCommentaire() != null && !cr.getCommentaire().trim().isEmpty()) {
                    tvCRCommentaireProf.setVisibility(View.VISIBLE);
                    tvCRCommentaireProf.setText("\"" + cr.getCommentaire().trim() + "\"");
                } else {
                    tvCRCommentaireProf.setVisibility(View.GONE);
                }
            } else {
                tvCRStatutBadge.setText("À évaluer");
                tvCRStatutBadge.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), R.color.badge_tp));
                btnNoterCR.setText("Évaluer / Noter");
                layoutCRCommentaireProf.setVisibility(View.GONE);
            }

            // Remarques de l'étudiant
            if (cr.getDescriptionEtudiant() != null && !cr.getDescriptionEtudiant().trim().isEmpty()) {
                layoutCRRemarqueEtudiant.setVisibility(View.VISIBLE);
                tvCRRemarqueEtudiant.setText(cr.getDescriptionEtudiant().trim());
            } else {
                layoutCRRemarqueEtudiant.setVisibility(View.GONE);
            }

            // Bouton Ouvrir
            btnOuvrirCR.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOuvrirCR(cr);
                }
            });

            // Bouton Noter
            btnNoterCR.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onNoterCR(cr);
                }
            });
        }
    }
}
