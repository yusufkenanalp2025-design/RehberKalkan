package com.yusuf.rehberkalkan;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int REQ_ROLE_CALL_SCREENING = 1001;
    private static final int REQ_PERMISSIONS = 1002;

    private LinearLayout setupCard;
    private Button btnRole;
    private Button btnContactsPerm;
    private Button btnNotifPerm;

    private TextView txtStatusBadge;
    private TextView txtStatusDesc;
    private Button btnToggleMain;
    private Button btnPauseHour;
    private Switch switchRepeat;
    private Button btnWhitelist;
    private LinearLayout historyContainer;
    private TextView txtHistoryCount;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable pauseTickRunnable = new Runnable() {
        @Override
        public void run() {
            refreshStatusUI();
            if (Prefs.isPaused(MainActivity.this)) {
                uiHandler.postDelayed(this, 15000);
            }
        }
    };

    private final BroadcastReceiver historyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshHistoryUI();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUI();
        refreshAll();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(MyCallScreeningService.ACTION_HISTORY_UPDATED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(historyReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(historyReceiver, filter);
        }
        refreshAll();
        if (Prefs.isPaused(this)) {
            uiHandler.postDelayed(pauseTickRunnable, 15000);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(pauseTickRunnable);
        try {
            unregisterReceiver(historyReceiver);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ROLE_CALL_SCREENING) {
            refreshAll();
            if (hasCallScreeningRole()) {
                Toast.makeText(this, "Arama engelleme yetkisi aktif!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refreshAll();
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F1F5F9"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(32));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Baslik
        TextView title = new TextView(this);
        title.setText("Rehber Kalkanı");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Rehberde olmayan gelen aramaları internetsiz, otomatik reddeder");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setTextColor(Color.parseColor("#64748B"));
        subtitle.setPadding(0, dp(2), 0, dp(16));
        root.addView(subtitle);

        // Kurulum / Izinler Karti
        setupCard = makeCard(Color.parseColor("#FFFBEB"), Color.parseColor("#F59E0B"));
        TextView setupTitle = new TextView(this);
        setupTitle.setText("İlk Kurulum İzinleri Gerekli");
        setupTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        setupTitle.setTypeface(Typeface.DEFAULT_BOLD);
        setupTitle.setTextColor(Color.parseColor("#92400E"));
        setupCard.addView(setupTitle);

        TextView setupDesc = new TextView(this);
        setupDesc.setText("Uygulamanın çalışması için aşağıdaki izinleri bir kez onaylayın (internet izni yoktur):");
        setupDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        setupDesc.setTextColor(Color.parseColor("#78350F"));
        setupDesc.setPadding(0, dp(4), 0, dp(10));
        setupCard.addView(setupDesc);

        btnRole = makeActionButton("1. Arama Engelleme Rolünü Ver", "#D97706", "#FFFFFF");
        btnRole.setOnClickListener(v -> requestCallScreeningRole());
        setupCard.addView(btnRole, marginParams(0, 0, 0, dp(8)));

        btnContactsPerm = makeActionButton("2. Rehber Okuma İzni Ver", "#D97706", "#FFFFFF");
        btnContactsPerm.setOnClickListener(v ->
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_PERMISSIONS));
        setupCard.addView(btnContactsPerm, marginParams(0, 0, 0, dp(8)));

        btnNotifPerm = makeActionButton("3. Sessiz Bildirim İzni Ver", "#D97706", "#FFFFFF");
        btnNotifPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_PERMISSIONS);
            }
        });
        setupCard.addView(btnNotifPerm);

        root.addView(setupCard, marginParams(0, 0, 0, dp(14)));

        // Ana Kontrol Karti
        LinearLayout mainCard = makeCard(Color.WHITE, Color.parseColor("#E2E8F0"));
        mainCard.setGravity(Gravity.CENTER_HORIZONTAL);

        txtStatusBadge = new TextView(this);
        txtStatusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        txtStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        txtStatusBadge.setPadding(dp(14), dp(6), dp(14), dp(6));
        mainCard.addView(txtStatusBadge, wrapMarginParams(0, 0, 0, dp(8)));

        txtStatusDesc = new TextView(this);
        txtStatusDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        txtStatusDesc.setTextColor(Color.parseColor("#475569"));
        txtStatusDesc.setGravity(Gravity.CENTER);
        mainCard.addView(txtStatusDesc, marginParams(0, 0, 0, dp(16)));

        btnToggleMain = makeBigButton("Korumayı Kapat", "#0F766E", "#FFFFFF");
        btnToggleMain.setOnClickListener(v -> {
            boolean next = !Prefs.isEnabled(this);
            Prefs.setEnabled(this, next);
            if (next) {
                Prefs.clearPause(this);
            }
            refreshStatusUI();
        });
        mainCard.addView(btnToggleMain, marginParams(0, 0, 0, dp(10)));

        btnPauseHour = makeActionButton("1 Saat Duraklat (Kargo Bekliyorum)", "#E2E8F0", "#0F172A");
        btnPauseHour.setOnClickListener(v -> {
            if (Prefs.isPaused(this)) {
                Prefs.clearPause(this);
                Toast.makeText(this, "Koruma tekrar aktif edildi", Toast.LENGTH_SHORT).show();
            } else {
                Prefs.setEnabled(this, true);
                Prefs.pauseForOneHour(this);
                uiHandler.postDelayed(pauseTickRunnable, 15000);
                Toast.makeText(this, "1 saatliğine duraklatıldı, süre bitince otomatik açılacak", Toast.LENGTH_LONG).show();
            }
            refreshStatusUI();
        });
        mainCard.addView(btnPauseHour);

        root.addView(mainCard, marginParams(0, 0, 0, dp(14)));

        // Akilli Ayarlar Karti
        LinearLayout settingsCard = makeCard(Color.WHITE, Color.parseColor("#E2E8F0"));

        LinearLayout repeatRow = new LinearLayout(this);
        repeatRow.setOrientation(LinearLayout.HORIZONTAL);
        repeatRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout repeatTextCol = new LinearLayout(this);
        repeatTextCol.setOrientation(LinearLayout.VERTICAL);

        TextView repeatTitle = new TextView(this);
        repeatTitle.setText("3 dk içinde 2. aramaya izin ver");
        repeatTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        repeatTitle.setTypeface(Typeface.DEFAULT_BOLD);
        repeatTitle.setTextColor(Color.parseColor("#0F172A"));
        repeatTextCol.addView(repeatTitle);

        TextView repeatSub = new TextView(this);
        repeatSub.setText("Aynı numara 3 dakika içinde tekrar ararsa (kurye/acil) telefon çalar");
        repeatSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        repeatSub.setTextColor(Color.parseColor("#64748B"));
        repeatTextCol.addView(repeatSub);

        LinearLayout.LayoutParams textColLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textColLp.rightMargin = dp(8);
        repeatRow.addView(repeatTextCol, textColLp);

        switchRepeat = new Switch(this);
        switchRepeat.setChecked(Prefs.isAllowRepeatCallers(this));
        switchRepeat.setOnCheckedChangeListener((buttonView, isChecked) ->
                Prefs.setAllowRepeatCallers(this, isChecked));
        repeatRow.addView(switchRepeat);
        settingsCard.addView(repeatRow, marginParams(0, 0, 0, dp(12)));

        btnWhitelist = makeActionButton("İzinli Liste (0 numara)", "#F1F5F9", "#0F766E");
        btnWhitelist.setOnClickListener(v -> showWhitelistDialog());
        settingsCard.addView(btnWhitelist);

        root.addView(settingsCard, marginParams(0, 0, 0, dp(18)));

        // Reddedilenler Basligi
        LinearLayout histHeader = new LinearLayout(this);
        histHeader.setOrientation(LinearLayout.HORIZONTAL);
        histHeader.setGravity(Gravity.CENTER_VERTICAL);

        txtHistoryCount = new TextView(this);
        txtHistoryCount.setText("Reddedilen Aramalar");
        txtHistoryCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        txtHistoryCount.setTypeface(Typeface.DEFAULT_BOLD);
        txtHistoryCount.setTextColor(Color.parseColor("#0F172A"));
        histHeader.addView(txtHistoryCount, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnClear = new TextView(this);
        btnClear.setText("Temizle");
        btnClear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnClear.setTextColor(Color.parseColor("#DC2626"));
        btnClear.setPadding(dp(8), dp(6), dp(4), dp(6));
        btnClear.setOnClickListener(v -> {
            Prefs.clearHistory(this);
            refreshHistoryUI();
        });
        histHeader.addView(btnClear);

        root.addView(histHeader, marginParams(0, 0, 0, dp(8)));

        // Gecmis listesi konteyneri
        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(historyContainer);

        setContentView(scroll);
    }

    private void refreshAll() {
        refreshSetupUI();
        refreshStatusUI();
        refreshWhitelistButton();
        refreshHistoryUI();
    }

    private void refreshSetupUI() {
        boolean roleOk = hasCallScreeningRole();
        boolean contactsOk = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        boolean notifOk = Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        btnRole.setVisibility(roleOk ? View.GONE : View.VISIBLE);
        btnContactsPerm.setVisibility(contactsOk ? View.GONE : View.VISIBLE);
        btnNotifPerm.setVisibility(notifOk ? View.GONE : View.VISIBLE);

        setupCard.setVisibility((roleOk && contactsOk && notifOk) ? View.GONE : View.VISIBLE);
    }

    private void refreshStatusUI() {
        boolean enabled = Prefs.isEnabled(this);
        boolean paused = Prefs.isPaused(this);

        if (!enabled) {
            setBadge(txtStatusBadge, "KORUMA KAPALI", "#FEE2E2", "#B91C1C");
            txtStatusDesc.setText("Tüm gelen aramalar normal şekilde çalar.");
            styleButton(btnToggleMain, "#0F766E", "#FFFFFF", dp(14));
            btnToggleMain.setText("Korumayı Aç");
            btnPauseHour.setText("1 Saat Duraklat (Kargo Bekliyorum)");
            styleButton(btnPauseHour, "#E2E8F0", "#0F172A", dp(10));
        } else if (paused) {
            long remMs = Prefs.getPausedUntil(this) - System.currentTimeMillis();
            long remMin = Math.max(1L, (remMs + 59999L) / 60000L);
            setBadge(txtStatusBadge, "DURAKLATILDI (" + remMin + " dk kaldı)", "#FEF3C7", "#B45309");
            txtStatusDesc.setText("Geçici olarak tüm aramalara izin veriliyor. Süre bitince otomatik açılacak.");
            styleButton(btnToggleMain, "#DC2626", "#FFFFFF", dp(14));
            btnToggleMain.setText("Korumayı Kapat");
            btnPauseHour.setText("Duraklatmayı İptal Et (" + remMin + " dk)");
            styleButton(btnPauseHour, "#FDE68A", "#92400E", dp(10));
        } else {
            setBadge(txtStatusBadge, "KORUMA AKTİF", "#DCFCE7", "#15803D");
            txtStatusDesc.setText("Rehberinizde kayıtlı olmayan tüm gelen aramalar otomatik reddediliyor.");
            styleButton(btnToggleMain, "#DC2626", "#FFFFFF", dp(14));
            btnToggleMain.setText("Korumayı Kapat");
            btnPauseHour.setText("1 Saat Duraklat (Kargo Bekliyorum)");
            styleButton(btnPauseHour, "#E2E8F0", "#0F172A", dp(10));
        }
    }

    private void refreshWhitelistButton() {
        int count = Prefs.getWhitelist(this).size();
        btnWhitelist.setText("İzinli Liste (" + count + " numara)");
    }

    private void refreshHistoryUI() {
        historyContainer.removeAllViews();
        List<Prefs.RejectedCall> list = Prefs.getRejectedCalls(this);
        txtHistoryCount.setText("Reddedilen Aramalar (" + list.size() + ")");

        if (list.isEmpty()) {
            LinearLayout emptyCard = makeCard(Color.WHITE, Color.parseColor("#E2E8F0"));
            TextView tv = new TextView(this);
            tv.setText("Henüz reddedilen arama yok.");
            tv.setTextColor(Color.parseColor("#64748B"));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tv.setGravity(Gravity.CENTER);
            emptyCard.addView(tv);
            historyContainer.addView(emptyCard);
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        for (Prefs.RejectedCall item : list) {
            LinearLayout card = makeCard(Color.WHITE, Color.parseColor("#E2E8F0"));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView numTv = new TextView(this);
            numTv.setText(item.number);
            numTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            numTv.setTypeface(Typeface.DEFAULT_BOLD);
            numTv.setTextColor(Color.parseColor("#0F172A"));
            topRow.addView(numTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView timeTv = new TextView(this);
            timeTv.setText(sdf.format(new Date(item.timestamp)));
            timeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            timeTv.setTextColor(Color.parseColor("#64748B"));
            topRow.addView(timeTv);
            card.addView(topRow);

            if (!"Gizli Numara".equals(item.number)) {
                LinearLayout btnRow = new LinearLayout(this);
                btnRow.setOrientation(LinearLayout.HORIZONTAL);
                btnRow.setPadding(0, dp(10), 0, 0);

                Button btnDial = makeSmallButton("Geri Ara", "#0F766E", "#FFFFFF");
                btnDial.setOnClickListener(v -> {
                    Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(item.number)));
                    startActivity(dial);
                });
                LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp1.rightMargin = dp(8);
                btnRow.addView(btnDial, lp1);

                boolean alreadyAllowed = Prefs.isWhitelisted(this, item.number);
                Button btnAllow = makeSmallButton(
                        alreadyAllowed ? "İzinli Listede" : "İzinli Yap",
                        alreadyAllowed ? "#DCFCE7" : "#F1F5F9",
                        alreadyAllowed ? "#15803D" : "#0F172A"
                );
                btnAllow.setEnabled(!alreadyAllowed);
                btnAllow.setOnClickListener(v -> {
                    Prefs.addToWhitelist(this, item.number);
                    Toast.makeText(this, item.number + " izinli listeye eklendi", Toast.LENGTH_SHORT).show();
                    refreshWhitelistButton();
                    refreshHistoryUI();
                });
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                btnRow.addView(btnAllow, lp2);

                card.addView(btnRow);
            }

            historyContainer.addView(card, marginParams(0, 0, 0, dp(8)));
        }
    }

    private void showWhitelistDialog() {
        Set<String> set = Prefs.getWhitelist(this);
        List<String> sorted = new ArrayList<>(set);
        Collections.sort(sorted);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("İzinli Liste (Rehberde Olmasa da Çalar)");

        if (sorted.isEmpty()) {
            builder.setMessage("İzinli listede henüz numara yok. Yeni numara ekleyebilir veya reddedilenler geçmişinden 'İzinli Yap' diyebilirsiniz.");
        } else {
            CharSequence[] items = sorted.toArray(new CharSequence[0]);
            builder.setItems(items, (dialog, which) -> {
                String selected = sorted.get(which);
                new AlertDialog.Builder(this)
                        .setTitle(selected)
                        .setMessage("Bu numarayı izinli listeden kaldırmak istiyor musunuz?")
                        .setPositiveButton("Kaldır", (d, w) -> {
                            Prefs.removeFromWhitelist(this, selected);
                            refreshWhitelistButton();
                            refreshHistoryUI();
                        })
                        .setNegativeButton("Vazgeç", null)
                        .show();
            });
        }

        builder.setPositiveButton("Numara Ekle", (d, w) -> showAddWhitelistDialog());
        builder.setNegativeButton("Kapat", null);
        builder.show();
    }

    private void showAddWhitelistDialog() {
        EditText input = new EditText(this);
        input.setHint("Örn: 05321234567");
        input.setInputType(InputType.TYPE_CLASS_PHONE);
        input.setPadding(dp(20), dp(14), dp(20), dp(14));

        new AlertDialog.Builder(this)
                .setTitle("İzinli Numara Ekle")
                .setView(input)
                .setPositiveButton("Ekle", (d, w) -> {
                    String num = input.getText().toString().trim();
                    if (!num.isEmpty()) {
                        Prefs.addToWhitelist(this, num);
                        refreshWhitelistButton();
                        refreshHistoryUI();
                        Toast.makeText(this, num + " eklendi", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private boolean hasCallScreeningRole() {
        RoleManager rm = (RoleManager) getSystemService(ROLE_SERVICE);
        return rm != null && rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
    }

    private void requestCallScreeningRole() {
        RoleManager rm = (RoleManager) getSystemService(ROLE_SERVICE);
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            Intent intent = rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING);
            startActivityForResult(intent, REQ_ROLE_CALL_SCREENING);
        } else {
            Toast.makeText(this, "Bu cihazda arama tarama rolü bulunamadı", Toast.LENGTH_LONG).show();
        }
    }

    // --- UI Yardimcilari ---

    private LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(14));
        gd.setStroke(dp(1), strokeColor);
        ll.setBackground(gd);
        return ll;
    }

    private Button makeBigButton(String text, String bgHex, String textHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(16), dp(16), dp(16), dp(16));
        styleButton(b, bgHex, textHex, dp(14));
        return b;
    }

    private Button makeActionButton(String text, String bgHex, String textHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(12), dp(11), dp(12), dp(11));
        styleButton(b, bgHex, textHex, dp(10));
        return b;
    }

    private Button makeSmallButton(String text, String bgHex, String textHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setMinimumHeight(0);
        b.setMinHeight(0);
        styleButton(b, bgHex, textHex, dp(8));
        return b;
    }

    private void styleButton(Button b, String bgHex, String textHex, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(radiusPx);
        b.setBackground(gd);
        b.setTextColor(Color.parseColor(textHex));
    }

    private void setBadge(TextView tv, String text, String bgHex, String textHex) {
        tv.setText(text);
        tv.setTextColor(Color.parseColor(textHex));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(dp(20));
        tv.setBackground(gd);
    }

    private LinearLayout.LayoutParams marginParams(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private LinearLayout.LayoutParams wrapMarginParams(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
