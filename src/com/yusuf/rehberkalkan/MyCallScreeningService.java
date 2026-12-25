package com.yusuf.rehberkalkan;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallScreeningService;

public class MyCallScreeningService extends CallScreeningService {

    public static final String CHANNEL_ID = "rejected_calls_silent";
    public static final String ACTION_HISTORY_UPDATED = "com.yusuf.rehberkalkan.HISTORY_UPDATED";

    @Override
    public void onScreenCall(Call.Details callDetails) {
        // Sadece gelen aramalari kontrol et, giden aramalara asla dokunma
        if (callDetails.getCallDirection() != Call.Details.DIRECTION_INCOMING) {
            allowCall(callDetails);
            return;
        }

        // Koruma kapaliysa veya 1 saatlik duraklatma aktifse izin ver
        if (!Prefs.isEnabled(this) || Prefs.isPaused(this)) {
            allowCall(callDetails);
            return;
        }

        // Rehber izni yoksa yanlislikla herkesi engellememek icin izin ver
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            allowCall(callDetails);
            return;
        }

        Uri handle = callDetails.getHandle();
        String rawNumber = (handle != null) ? handle.getSchemeSpecificPart() : null;
        boolean isHidden = (rawNumber == null || rawNumber.trim().isEmpty());

        if (!isHidden) {
            // Izinli listede mi?
            if (Prefs.isWhitelisted(this, rawNumber)) {
                allowCall(callDetails);
                return;
            }

            // Rehberde kayitli mi?
            if (isNumberInContacts(rawNumber)) {
                allowCall(callDetails);
                return;
            }

            // 3 dakika icinde 2. kez ariyorsa (kurye / acil durum istisnasi)
            if (Prefs.isAllowRepeatCallers(this) && Prefs.wasRejectedRecently(this, rawNumber)) {
                allowCall(callDetails);
                return;
            }
        }

        // Rehberde yok -> Aramayi reddet!
        String displayNumber = isHidden ? "Gizli Numara" : rawNumber.trim();
        if (!isHidden) {
            Prefs.markRejectedNow(this, displayNumber);
        }
        Prefs.addRejectedCall(this, displayNumber, System.currentTimeMillis());

        CallResponse response = new CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build();
        respondToCall(callDetails, response);

        showSilentNotification(displayNumber);

        // Acik ekran varsa listeyi guncellemesi icin yerel yayin gonder
        Intent updateIntent = new Intent(ACTION_HISTORY_UPDATED);
        updateIntent.setPackage(getPackageName());
        sendBroadcast(updateIntent);
    }

    private void allowCall(Call.Details callDetails) {
        CallResponse response = new CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build();
        respondToCall(callDetails, response);
    }

    private boolean isNumberInContacts(String phoneNumber) {
        Cursor cursor = null;
        try {
            Uri lookupUri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(phoneNumber)
            );
            String[] projection = new String[]{ContactsContract.PhoneLookup._ID};
            cursor = getContentResolver().query(lookupUri, projection, null, null, null);
            return cursor != null && cursor.moveToFirst();
        } catch (Exception e) {
            // Hata olursa guvenli tarafta kalip aramaya izin ver
            return true;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void showSilentNotification(String displayNumber) {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Reddedilen Aramalar (Sessiz)",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("Rehberde olmayan reddedilen aramalar icin sessiz bildirim");
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.enableLights(false);
        nm.createNotificationChannel(channel);

        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(displayNumber + " reddedildi")
                .setContentText("Rehberde kayıtlı olmadığı için engellendi")
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();

        int notifId = (int) (System.currentTimeMillis() & 0x7FFFFFFF);
        nm.notify(notifId, notification);
    }
}
