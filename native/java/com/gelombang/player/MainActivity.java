package com.gelombang.player;

import android.os.Bundle;
import android.webkit.WebView;

import androidx.activity.OnBackPressedCallback;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Plugin lokal harus didaftarkan SEBELUM super.onCreate
        registerPlugin(MusicBridgePlugin.class);
        super.onCreate(savedInstanceState);

        // Izinkan audio diputar tanpa sentuhan layar (dibutuhkan saat dikontrol dari widget)
        if (getBridge() != null && getBridge().getWebView() != null) {
            getBridge().getWebView().getSettings().setMediaPlaybackRequiresUserGesture(false);
        }

        // Tombol Back: tutup panel/riwayat dulu, jika sudah di halaman utama
        // aplikasi hanya diminimalkan (musik tetap jalan), bukan ditutup.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                WebView wv = getBridge() != null ? getBridge().getWebView() : null;
                if (wv != null && wv.canGoBack()) {
                    wv.goBack();
                } else {
                    moveTaskToBack(true);
                }
            }
        });
    }
}
