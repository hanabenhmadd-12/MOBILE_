package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Enseignant;
import com.example.myapplication.model.Etudiant;
import com.example.myapplication.model.Utilisateur;
import com.example.myapplication.vue.UiMotion;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter RecyclerView pour afficher la liste des profils avec recherche intégrée,
 * coordonnées complètes (email, matières, filières) et déclenchement de la discussion.
 */
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    private final List<Utilisateur> contactsOriginal;
    private final List<Utilisateur> contactsFiltered;
    private final OnContactClickListener listener;

    public interface OnContactClickListener {
        void onContactClick(Utilisateur contact);
    }

    public ContactAdapter(List<Utilisateur> contacts, OnContactClickListener listener) {
        this.contactsOriginal = new ArrayList<>(contacts);
        this.contactsFiltered = new ArrayList<>(contacts);
        this.listener = listener;
    }

    public void updateList(List<Utilisateur> newContacts) {
        this.contactsOriginal.clear();
        this.contactsOriginal.addAll(newContacts);
        this.contactsFiltered.clear();
        this.contactsFiltered.addAll(newContacts);
        notifyDataSetChanged();
    }

    public void filtrer(String query) {
        contactsFiltered.clear();
        if (query == null || query.trim().isEmpty()) {
            contactsFiltered.addAll(contactsOriginal);
        } else {
            String lower = query.trim().toLowerCase();
            for (Utilisateur u : contactsOriginal) {
                boolean correspond = false;

                if (u.getNom() != null && u.getNom().toLowerCase().contains(lower)) {
                    correspond = true;
                } else if (u.getEmail() != null && u.getEmail().toLowerCase().contains(lower)) {
                    correspond = true;
                } else if (u instanceof Enseignant) {
                    Enseignant e = (Enseignant) u;
                    if (e.getMatieres() != null) {
                        for (String m : e.getMatieres()) {
                            if (m.toLowerCase().contains(lower)) {
                                correspond = true;
                                break;
                            }
                        }
                    }
                    if (!correspond && e.getFilieres() != null) {
                        for (String f : e.getFilieres()) {
                            if (f.toLowerCase().contains(lower)) {
                                correspond = true;
                                break;
                            }
                        }
                    }
                } else if (u instanceof Etudiant) {
                    Etudiant et = (Etudiant) u;
                    if (et.getFiliere() != null && et.getFiliere().toLowerCase().contains(lower)) {
                        correspond = true;
                    }
                }

                if (correspond) {
                    contactsFiltered.add(u);
                }
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return contactsFiltered.size();
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Utilisateur contact = contactsFiltered.get(position);
        holder.bind(contact, listener);
    }

    @Override
    public int getItemCount() {
        return contactsFiltered.size();
    }

    public static class ContactViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivContactIcon;
        private final TextView tvContactNom;
        private final TextView tvContactRoleBadge;
        private final TextView tvContactEmail;
        private final TextView tvContactDetails;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            ivContactIcon = itemView.findViewById(R.id.ivContactIcon);
            tvContactNom = itemView.findViewById(R.id.tvContactNom);
            tvContactRoleBadge = itemView.findViewById(R.id.tvContactRoleBadge);
            tvContactEmail = itemView.findViewById(R.id.tvContactEmail);
            tvContactDetails = itemView.findViewById(R.id.tvContactDetails);
        }

        public void bind(final Utilisateur contact, final OnContactClickListener listener) {
            tvContactNom.setText(contact.getNom() != null ? contact.getNom() : "Utilisateur");
            tvContactEmail.setText(contact.getEmail() != null ? contact.getEmail() : "");

            if ("enseignant".equalsIgnoreCase(contact.getRole())) {
                ivContactIcon.setImageResource(R.drawable.ic_teacher);
                tvContactRoleBadge.setText("Enseignant");

                if (contact instanceof Enseignant) {
                    Enseignant e = (Enseignant) contact;
                    StringBuilder sb = new StringBuilder();
                    if (e.getMatieres() != null && !e.getMatieres().isEmpty()) {
                        sb.append("Matières : ").append(String.join(", ", e.getMatieres()));
                    }
                    if (e.getFilieres() != null && !e.getFilieres().isEmpty()) {
                        if (sb.length() > 0) sb.append(" • ");
                        sb.append("Filières : ").append(String.join(", ", e.getFilieres()));
                    }
                    tvContactDetails.setText(sb.toString());
                    tvContactDetails.setVisibility(sb.length() > 0 ? View.VISIBLE : View.GONE);
                } else {
                    tvContactDetails.setVisibility(View.GONE);
                }
            } else {
                ivContactIcon.setImageResource(R.drawable.ic_school);
                tvContactRoleBadge.setText("Étudiant");

                if (contact instanceof Etudiant) {
                    Etudiant et = (Etudiant) contact;
                    if (et.getFiliere() != null && !et.getFiliere().isEmpty()) {
                        tvContactDetails.setText("Filière : " + et.getFiliere());
                        tvContactDetails.setVisibility(View.VISIBLE);
                    } else {
                        tvContactDetails.setVisibility(View.GONE);
                    }
                } else {
                    tvContactDetails.setVisibility(View.GONE);
                }
            }

            itemView.setOnClickListener(v -> {
                UiMotion.animatePress(itemView);
                if (listener != null) {
                    listener.onContactClick(contact);
                }
            });
        }
    }
}