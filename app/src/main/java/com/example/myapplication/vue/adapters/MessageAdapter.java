package com.example.myapplication.vue.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Message;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour la messagerie instantanée, gérant les bulles envoyées et reçues.
 */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private final List<Message> messages;
    private final String currentUserId;

    public MessageAdapter(List<Message> messages, String currentUserId) {
        this.messages = messages;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        Message msg = messages.get(position);
        if (msg.getIdExpediteur() != null && msg.getIdExpediteur().equals(currentUserId)) {
            return VIEW_TYPE_SENT;
        } else {
            return VIEW_TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);
        if (holder.getItemViewType() == VIEW_TYPE_SENT) {
            ((SentMessageViewHolder) holder).bind(msg);
        } else {
            ((ReceivedMessageViewHolder) holder).bind(msg);
        }
    }

    @Override
    public int getItemCount() {
        return messages != null ? messages.size() : 0;
    }

    public static class SentMessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessageSentText;
        private final TextView tvMessageSentDate;

        public SentMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessageSentText = itemView.findViewById(R.id.tvMessageSentText);
            tvMessageSentDate = itemView.findViewById(R.id.tvMessageSentDate);
        }

        public void bind(Message message) {
            tvMessageSentText.setText(message.getTexte());
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            tvMessageSentDate.setText(sdf.format(new Date(message.getDate())));
        }
    }

    public static class ReceivedMessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessageReceivedText;
        private final TextView tvMessageReceivedDate;

        public ReceivedMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessageReceivedText = itemView.findViewById(R.id.tvMessageReceivedText);
            tvMessageReceivedDate = itemView.findViewById(R.id.tvMessageReceivedDate);
        }

        public void bind(Message message) {
            tvMessageReceivedText.setText(message.getTexte());
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            tvMessageReceivedDate.setText(sdf.format(new Date(message.getDate())));
        }
    }
}