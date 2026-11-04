package com.example.xoxoyunu;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Random;

public class MainActivity extends AppCompatActivity {

    Button[] butonlar = new Button[9];
    TextView txtDurum, txtMod;
    Button btnYeniOyun, btnSavunma, btnSaldiri;

    final String ROBOT = "X";
    final String INSAN = "O";

    boolean saldiriModu = false;   // false = savunma, true = saldırı
    boolean insanSirasi = false;
    boolean oyunBitti = false;

    Handler handler = new Handler(Looper.getMainLooper());
    Random random = new Random();

    int[][] kazanma = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + 16, bars.top + 16, bars.right + 16, bars.bottom + 16);
            return insets;
        });

        txtDurum = findViewById(R.id.txtDurum);
        txtMod = findViewById(R.id.txtMod);
        btnYeniOyun = findViewById(R.id.btnYeniOyun);
        btnSavunma = findViewById(R.id.btnSavunma);
        btnSaldiri = findViewById(R.id.btnSaldiri);

        for (int i = 0; i < 9; i++) {
            int id = getResources().getIdentifier("btn" + i, "id", getPackageName());
            butonlar[i] = findViewById(id);
            butonlar[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    insanHamlesi((Button) v);
                }
            });
        }

        btnYeniOyun.setOnClickListener(v -> yeniOyun());

        btnSavunma.setOnClickListener(v -> {
            saldiriModu = false;
            yeniOyun();
        });

        btnSaldiri.setOnClickListener(v -> {
            saldiriModu = true;
            yeniOyun();
        });

        yeniOyun();
    }

    // ---------- OYUN AKIŞI ----------

    private void yeniOyun() {
        handler.removeCallbacksAndMessages(null);
        for (Button b : butonlar) {
            b.setText("");
        }
        oyunBitti = false;
        insanSirasi = false;
        txtMod.setText(saldiriModu ? "Mod: Saldırı" : "Mod: Savunma");
        txtDurum.setText("Robot düşünüyor...");

        // İlk hamleyi robot yapar
        handler.postDelayed(() -> robotHamlesi(), 600);
    }

    private void insanHamlesi(Button b) {
        if (oyunBitti || !insanSirasi || !b.getText().toString().isEmpty()) {
            return;
        }

        b.setText(INSAN);
        insanSirasi = false;

        if (oyunSonuKontrol()) {
            return;
        }

        txtDurum.setText("Robot düşünüyor...");
        handler.postDelayed(() -> robotHamlesi(), 600);
    }

    private void robotHamlesi() {
        if (oyunBitti) return;

        String[] tahta = tahtayiAl();
        int hamle = saldiriModu ? saldiriHamlesi(tahta) : savunmaHamlesi(tahta);

        butonlar[hamle].setText(ROBOT);

        if (oyunSonuKontrol()) {
            return;
        }

        insanSirasi = true;
        txtDurum.setText("Sıra sende (O)");
    }

    private boolean oyunSonuKontrol() {
        String[] tahta = tahtayiAl();
        String kazanan = kazananiBul(tahta);

        if (kazanan.equals(ROBOT)) {
            txtDurum.setText("Robot kazandı!");
            oyunBitti = true;
        } else if (kazanan.equals(INSAN)) {
            txtDurum.setText("Sen kazandın!");
            oyunBitti = true;
        } else if (bosKareSayisi(tahta) == 0) {
            txtDurum.setText("Berabere!");
            oyunBitti = true;
        }
        return oyunBitti;
    }

    // ---------- SAVUNMA MODU ----------
    // Öncelik: 1) kazan  2) rakibi engelle  3) kaybettirmeyen en iyi kare (merkez, köşe, kenar)

    private int savunmaHamlesi(String[] t) {
        if (bosKareSayisi(t) == 9) {
            return 4; // merkezle başla
        }

        int k = kazanmaHamlesiBul(t, ROBOT);
        if (k != -1) return k;

        k = kazanmaHamlesiBul(t, INSAN);
        if (k != -1) return k;

        int[] oncelik = {4, 0, 2, 6, 8, 1, 3, 5, 7};
        for (int i : oncelik) {
            if (t[i].isEmpty()) {
                t[i] = ROBOT;
                int skor = minimax(t, 0, false);
                t[i] = "";
                if (skor >= 0) {   // bu hamle robotu kaybettirmiyor
                    return i;
                }
            }
        }
        return ilkBosKare(t);
    }

    // ---------- SALDIRI MODU ----------
    // Köşeyle başlar. En iyi skorlu hamleler arasından, rakibin hata yapabileceği
    // en çok cevabı (tuzağı) olan hamleyi seçer.

    private int saldiriHamlesi(String[] t) {
        if (bosKareSayisi(t) == 9) {
            int[] koseler = {0, 2, 6, 8};
            return koseler[random.nextInt(koseler.length)];
        }

        int enSkor = Integer.MIN_VALUE;
        int enTuzak = -1;
        int enKare = -1;

        for (int i = 0; i < 9; i++) {
            if (!t[i].isEmpty()) continue;

            t[i] = ROBOT;
            int skor = minimax(t, 0, false);

            int tuzak = 0;
            if (kazananiBul(t).isEmpty()) {
                for (int j = 0; j < 9; j++) {
                    if (t[j].isEmpty()) {
                        t[j] = INSAN;
                        if (minimax(t, 1, true) > 0) {
                            tuzak++;   // bu cevap insanı kaybettirir
                        }
                        t[j] = "";
                    }
                }
            }
            t[i] = "";

            if (skor > enSkor || (skor == enSkor && tuzak > enTuzak)) {
                enSkor = skor;
                enTuzak = tuzak;
                enKare = i;
            }
        }
        return enKare;
    }

    // ---------- MINIMAX ----------

    private int minimax(String[] t, int derinlik, boolean robotSirasi) {
        String kazanan = kazananiBul(t);
        if (kazanan.equals(ROBOT)) return 10 - derinlik;
        if (kazanan.equals(INSAN)) return derinlik - 10;
        if (bosKareSayisi(t) == 0) return 0;

        if (robotSirasi) {
            int en = Integer.MIN_VALUE;
            for (int i = 0; i < 9; i++) {
                if (t[i].isEmpty()) {
                    t[i] = ROBOT;
                    en = Math.max(en, minimax(t, derinlik + 1, false));
                    t[i] = "";
                }
            }
            return en;
        } else {
            int en = Integer.MAX_VALUE;
            for (int i = 0; i < 9; i++) {
                if (t[i].isEmpty()) {
                    t[i] = INSAN;
                    en = Math.min(en, minimax(t, derinlik + 1, true));
                    t[i] = "";
                }
            }
            return en;
        }
    }

    // ---------- YARDIMCI METOTLAR ----------

    // Verilen oyuncunun tek hamlede kazanabileceği kareyi bulur, yoksa -1
    private int kazanmaHamlesiBul(String[] t, String oyuncu) {
        for (int i = 0; i < 9; i++) {
            if (t[i].isEmpty()) {
                t[i] = oyuncu;
                boolean kazandi = kazananiBul(t).equals(oyuncu);
                t[i] = "";
                if (kazandi) return i;
            }
        }
        return -1;
    }

    private int ilkBosKare(String[] t) {
        for (int i = 0; i < 9; i++) {
            if (t[i].isEmpty()) return i;
        }
        return -1;
    }

    private String[] tahtayiAl() {
        String[] tahta = new String[9];
        for (int i = 0; i < 9; i++) {
            tahta[i] = butonlar[i].getText().toString();
        }
        return tahta;
    }

    private String kazananiBul(String[] t) {
        for (int[] k : kazanma) {
            if (!t[k[0]].isEmpty() && t[k[0]].equals(t[k[1]]) && t[k[1]].equals(t[k[2]])) {
                return t[k[0]];
            }
        }
        return "";
    }

    private int bosKareSayisi(String[] t) {
        int sayi = 0;
        for (String s : t) {
            if (s.isEmpty()) sayi++;
        }
        return sayi;
    }
}