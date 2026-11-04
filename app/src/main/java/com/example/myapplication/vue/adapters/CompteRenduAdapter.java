package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.CompteRendu;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'affichage de la liste des comptes rendus remis.
 */
public class CompteRenduAdapter extends RecyclerView.Adapter<CompteRenduAdapter.CompteRenduViewHolder> {

    private final List<CompteRendu> comptesRendus;
    private final OnCRClickListener listener;

    public interface OnCRClickListener {
        void onOuvrirCR(CompteRendu cr);
    }

    public CompteRenduAdapter(List<CompteRendu> comptesRendus, OnCRClickListener listener) {
        this.comptesRendus = comptesRendus;
        this.listener = listener;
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
        CompteRendu cr = comptesRendus.get(position);
        holder.bind(cr, listener);
    }

    @Override
    public int getItemCount() {
        return comptesRendus != null ? comptesRendus.size() : 0;
    }

    public static class CompteRenduViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvCRDocumentTitre;
        private final TextView tvCREtudiantNom;
        private final TextView tvCRDate;
        private final Button btnOuvrirCR;

        public CompteRenduViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCRDocumentTitre = itemView.findViewById(R.id.tvCRDocumentTitre);
            tvCREtudiantNom = itemView.findViewById(R.id.tvCREtudiantNom);
            tvCRDate = itemView.findViewById(R.id.tvCRDate);
            btnOuvrirCR = itemView.findViewById(R.id.btnOuvrirCR);
        }

        public void bind(final CompteRendu cr, final OnCRClickListener listener) {
            String txtDoc = itemView.getContext().getString(R.string.label_document_ref, cr.getTitreDocument());
            tvCRDocumentTitre.setText(txtDoc);

            String txtEtudiant = itemView.getContext().getString(R.string.label_soumis_par, cr.getNomEtudiant());
            tvCREtudiantNom.setText(txtEtudiant);

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            String dateFormatted = sdf.format(new Date(cr.getDate()));
            String textDate = itemView.getContext().getString(R.string.label_date, dateFormatted);
            tvCRDate.setText(textDate);

            btnOuvrirCR.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onOuvrirCR(cr);
                    }
                }
            });
        }
    }
}