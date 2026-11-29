package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.AppNotification;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter pour l'affichage de la liste des notifications dans le Centre de Notifications UniConnect.
 */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    private final List<AppNotification> notifications;

    public NotificationAdapter(List<AppNotification> notifications) {
        this.notifications = notifications;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        AppNotification notif = notifications.get(position);
        holder.bind(notif);
    }

    @Override
    public int getItemCount() {
        return notifications != null ? notifications.size() : 0;
    }

    public static class NotificationViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivNotifIcon;
        private final TextView tvNotifTitre;
        private final TextView tvNotifMessage;
        private final TextView tvNotifDate;
        private final View viewUnreadDot;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            ivNotifIcon = itemView.findViewById(R.id.ivNotifIcon);
            tvNotifTitre = itemView.findViewById(R.id.tvNotifTitre);
            tvNotifMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvNotifDate = itemView.findViewById(R.id.tvNotifDate);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }

        public void bind(AppNotification notif) {
            tvNotifTitre.setText(notif.getTitre());
            tvNotifMessage.setText(notif.getMessage());

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            tvNotifDate.setText(sdf.format(new Date(notif.getDate())));

            viewUnreadDot.setVisibility(notif.isLu() ? View.GONE : View.VISIBLE);

            // Icônes personnalisées selon le type
            String type = notif.getType() != null ? notif.getType().toUpperCase() : "";
            if (type.contains("NOTE")) {
                ivNotifIcon.setImageResource(R.drawable.ic_grade);
                ivNotifIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.colorAccent));
            } else if (type.contains("TP") || type.contains("CR")) {
                ivNotifIcon.setImageResource(R.drawable.ic_assignment);
                ivNotifIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.primary));
            } else if (type.contains("MESSAGE")) {
                ivNotifIcon.setImageResource(R.drawable.ic_chat);
                ivNotifIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.secondary));
            } else {
                ivNotifIcon.setImageResource(R.drawable.ic_notifications);
                ivNotifIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.primary));
            }
        }
    }
}
