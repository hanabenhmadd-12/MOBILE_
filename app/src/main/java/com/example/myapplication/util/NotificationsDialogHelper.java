package com.example.myapplication.util;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.AppNotification;
import com.example.myapplication.vue.adapters.NotificationAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Assistant pour l'affichage de la boîte de dialogue du Centre de Notifications UniConnect.
 */
public class NotificationsDialogHelper {

    public static void show(final Activity activity, final String role, final String userId, final Runnable onDismissCallback) {
        if (activity == null || activity.isFinishing()) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_notifications, null);
        builder.setView(view);

        final AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        final RecyclerView rvNotifications = view.findViewById(R.id.rvNotifications);
        final TextView tvEmptyNotifs = view.findViewById(R.id.tvEmptyNotifs);
        Button btnMarquerToutLu = view.findViewById(R.id.btnMarquerToutLu);
        Button btnFermer = view.findViewById(R.id.btnFermerNotifs);

        rvNotifications.setLayoutManager(new LinearLayoutManager(activity));

        final LocalDatabaseHelper db = LocalDatabaseHelper.getInstance(activity);
        final List<AppNotification> list = new ArrayList<>(db.getNotifications(role, userId));
        final NotificationAdapter adapter = new NotificationAdapter(list);
        rvNotifications.setAdapter(adapter);

        if (list.isEmpty()) {
            tvEmptyNotifs.setVisibility(View.VISIBLE);
            rvNotifications.setVisibility(View.GONE);
        } else {
            tvEmptyNotifs.setVisibility(View.GONE);
            rvNotifications.setVisibility(View.VISIBLE);
        }

        btnMarquerToutLu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                db.markAllNotificationsAsRead();
                list.clear();
                list.addAll(db.getNotifications(role, userId));
                adapter.notifyDataSetChanged();
            }
        });

        btnFermer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.setOnDismissListener(dialog1 -> {
            if (onDismissCallback != null) onDismissCallback.run();
        });

        dialog.show();
    }
}
