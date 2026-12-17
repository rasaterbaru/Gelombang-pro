package com.gelombang.player;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

public class MusicWidgetProvider extends AppWidgetProvider {

    public static final String PREFS = "gelombang_widget";
    public static final String KEY_TITLE = "title";
    public static final String KEY_SUBTITLE = "subtitle";
    public static final String KEY_PLAYING = "playing";
    public static final String KEY_PENDING = "pending_action";
    public static final String KEY_PENDING_TS = "pending_ts";

    public static final String ACTION_PLAY_PAUSE = "com.gelombang.player.WIDGET_PLAY_PAUSE";
    public static final String ACTION_NEXT = "com.gelombang.player.WIDGET_NEXT";
    public static final String ACTION_PREV = "com.gelombang.player.WIDGET_PREV";

    private static final String DEFAULT_TITLE = "Gelombang";
    private static final String DEFAULT_SUBTITLE = "Ketuk untuk membuka pemutar";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        RemoteViews views = buildViews(context);
        for (int id : appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String a = intent.getAction();
        if (ACTION_PLAY_PAUSE.equals(a)) {
            handleAction(context, "playpause");
        } else if (ACTION_NEXT.equals(a)) {
            handleAction(context, "next");
        } else if (ACTION_PREV.equals(a)) {
            handleAction(context, "prev");
        }
    }

    private static void handleAction(Context context, String action) {
        MusicBridgePlugin plugin = MusicBridgePlugin.getInstance();
        if (plugin != null && plugin.isActive()) {
            // Aplikasi hidup: kirim langsung ke JavaScript
            plugin.dispatchWidgetAction(action);
            return;
        }

        // Aplikasi belum berjalan: simpan aksi, lalu buka aplikasi
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
            .putString(KEY_PENDING, action)
            .putLong(KEY_PENDING_TS, System.currentTimeMillis())
            .apply();

        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(launch);
            } catch (Exception ignored) {
            }
        }
    }

    /** Perbarui semua widget yang terpasang di layar utama. */
    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, MusicWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(cn);
        if (ids != null && ids.length > 0) {
            manager.updateAppWidget(ids, buildViews(context));
        }
    }

    private static RemoteViews buildViews(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String title = sp.getString(KEY_TITLE, DEFAULT_TITLE);
        String subtitle = sp.getString(KEY_SUBTITLE, DEFAULT_SUBTITLE);
        boolean playing = sp.getBoolean(KEY_PLAYING, false);

        if (title == null || title.length() == 0) {
            title = DEFAULT_TITLE;
        }
        if (subtitle == null || subtitle.length() == 0) {
            subtitle = DEFAULT_SUBTITLE;
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_music);
        views.setTextViewText(R.id.w_title, title);
        views.setTextViewText(R.id.w_sub, subtitle);
        views.setImageViewResource(R.id.w_play, playing ? R.drawable.ic_widget_pause : R.drawable.ic_widget_play);

        views.setOnClickPendingIntent(R.id.w_prev, actionIntent(context, ACTION_PREV, 1));
        views.setOnClickPendingIntent(R.id.w_play, actionIntent(context, ACTION_PLAY_PAUSE, 2));
        views.setOnClickPendingIntent(R.id.w_next, actionIntent(context, ACTION_NEXT, 3));

        Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open != null) {
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent openPi = PendingIntent.getActivity(
                context, 10, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.w_info, openPi);
        }
        return views;
    }

    private static PendingIntent actionIntent(Context context, String action, int requestCode) {
        Intent intent = new Intent(context, MusicWidgetProvider.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
