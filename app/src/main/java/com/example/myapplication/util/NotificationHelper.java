package com.example.myapplication.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.myapplication.R;
import com.example.myapplication.data.LocalDatabaseHelper;
import com.example.myapplication.model.AppNotification;

/**
 * Assistant de notifications pour UniConnect FSS.
 * Déclenche les notifications système Android et enregistre l'historique dans la base locale (Centre de notifications).
 */
public class NotificationHelper {

    private static final String CHANNEL_ID = "uniconnect_notifications_channel";
    private static final String CHANNEL_NAME = "Notifications UniConnect FSS";
    private static final String CHANNEL_DESC = "Alertes pour les publications de cours, dépôts de TP, notes et messages.";

    private static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && context != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showNotification(Context context, String title, String message, int notificationId) {
        if (context == null) return;
        createNotificationChannel(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_school)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
            // Permission POST_NOTIFICATIONS non accordée sur Android 13+
        } catch (Exception ignored) {
        }
    }

    /**
     * Notification lors de la publication d'un cours ou TP par un enseignant.
     */
    public static void notifyDocumentPublie(Context context, String titreDocument, String type, String matiere, String filiere) {
        if (context == null) return;
        String title = "Nouveau " + type + " publié !";
        String message = "\"" + titreDocument + "\" en " + matiere + " pour la filière " + filiere + ".";
        int notifId = (int) (System.currentTimeMillis() % 100000);
        showNotification(context, title, message, notifId);

        // Sauvegarde dans la base de données in-app
        AppNotification notif = new AppNotification(
                "notif_doc_" + System.currentTimeMillis(),
                title,
                message,
                type,
                System.currentTimeMillis(),
                false,
                "etudiant",
                "all"
        );
        LocalDatabaseHelper.getInstance(context).saveNotification(notif);
    }

    /**
     * Notification lors du dépôt d'un compte rendu par un étudiant.
     */
    public static void notifyCompteRenduDepose(Context context, String titreDocument, String nomEtudiant) {
        if (context == null) return;
        String title = "Compte Rendu Soumis !";
        String message = (nomEtudiant != null ? nomEtudiant : "Un étudiant") +
                " a déposé son compte rendu pour le TP \"" + titreDocument + "\".";
        int notifId = (int) (System.currentTimeMillis() % 100000);
        showNotification(context, title, message, notifId);

        // Sauvegarde dans la base de données in-app pour les enseignants
        AppNotification notif = new AppNotification(
                "notif_cr_depot_" + System.currentTimeMillis(),
                "Nouveau CR : " + titreDocument,
                message,
                "CR",
                System.currentTimeMillis(),
                false,
                "enseignant",
                "all"
        );
        LocalDatabaseHelper.getInstance(context).saveNotification(notif);
    }

    /**
     * Notification lors de la notation d'un compte rendu par le professeur.
     */
    public static void notifyCompteRenduNote(Context context, String etudiantNom, String titreDocument, double note, String commentaire) {
        if (context == null) return;
        String title = "TP Noté : " + String.format("%.2f", note) + " / 20 !";
        String message = "Votre compte rendu pour \"" + titreDocument + "\" a été évalué." +
                (commentaire != null && !commentaire.isEmpty() ? " Remarque : " + commentaire : "");
        int notifId = (int) (System.currentTimeMillis() % 100000);
        showNotification(context, title, message, notifId);

        // Sauvegarde dans la base de données in-app
        AppNotification notif = new AppNotification(
                "notif_cr_note_" + System.currentTimeMillis(),
                title,
                message,
                "NOTE",
                System.currentTimeMillis(),
                false,
                "etudiant",
                "all"
        );
        LocalDatabaseHelper.getInstance(context).saveNotification(notif);
    }

    /**
     * Notification de message de discussion.
     */
    public static void notifyMessageEnvoye(Context context, String destinataireNom, String texteMessage) {
        if (context == null) return;
        String title = "Message pour " + destinataireNom;
        showNotification(context, title, texteMessage, (int) (System.currentTimeMillis() % 100000));
    }

    /**
     * Notification de note d'examen enregistrée.
     */
    public static void notifyNoteEnregistree(Context context, String etudiantNom, String matiere, double valeurNote) {
        if (context == null) return;
        String title = "Nouvelle Note : " + matiere;
        String message = "Note attribuée à " + etudiantNom + " : " + String.format("%.2f", valeurNote) + "/20.";
        showNotification(context, title, message, (int) (System.currentTimeMillis() % 100000));

        AppNotification notif = new AppNotification(
                "notif_note_" + System.currentTimeMillis(),
                title,
                message,
                "NOTE",
                System.currentTimeMillis(),
                false,
                "etudiant",
                "all"
        );
        LocalDatabaseHelper.getInstance(context).saveNotification(notif);
    }
}
