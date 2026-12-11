package com.moneypilot.easyclicker;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "clickyar_reminders";

    @Override public void onReceive(Context context, Intent intent) {
        android.content.SharedPreferences prefs = context.getSharedPreferences("clicker_settings", Context.MODE_PRIVATE);
        prefs.edit().remove("reminder_at").apply();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "یادآورهای کلیک‌یار", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("اعلان یادآور انتخاب‌شده توسط کاربر");
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(context, 7302, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL_ID) : new Notification.Builder(context);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("یادآور کلیک‌یار")
                .setContentText("زمان یادآوری رسید؛ برای اجرا وارد برنامه شو و خودت دکمه شروع را بزن.")
                .setStyle(new Notification.BigTextStyle().bigText("این فقط یک یادآور است. هیچ کلیکی خودکار شروع نشده؛ در صورت نیاز برنامه را باز کن و دکمه شروع را خودت بزن."))
                .setAutoCancel(true).setContentIntent(content).setCategory(Notification.CATEGORY_REMINDER).build();
        manager.notify(7301, notification);
    }
}
