package kg.ucredit.mobile;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONObject;

/**
 * Приложение клиента: показывает экраны из папки app/ и отправляет заявки на сервер.
 * Кабинета сотрудника здесь нет, это отдельный сайт на компьютере.
 */
public class MainActivity extends Activity {
    private static final String ROOT = "file:///android_asset/app/";
    private static final int PICK_PHOTO = 1;

    private ValueCallback<Uri[]> photo;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(0xFF0C2D6B);

        TextView note = new TextView(this);
        note.setText("Учебное демо. Не вводите настоящие данные");
        note.setTextSize(12);
        note.setTextColor(0xFFFFFFFF);
        note.setBackgroundColor(0xFF0C2D6B);
        note.setGravity(Gravity.CENTER);
        note.setPadding(8, 10, 8, 10);

        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        // Крупный шрифт телефона учитываем, но до 130 %: дальше экраны не проверялись
        web.getSettings().setTextZoom(Math.min(web.getSettings().getTextZoom(), 130));
        web.addJavascriptInterface(new Finder(web), "Phone"); // страницы только из APK, чужие сюда не загружаются
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("tel:")) open(new Intent(Intent.ACTION_DIAL, Uri.parse(url)));
                return true; // другие адреса демо не открывает
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> result, FileChooserParams params) {
                if (photo != null) photo.onReceiveValue(null);
                photo = result;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
                try {
                    startActivityForResult(pick, PICK_PHOTO);
                    return true;
                } catch (ActivityNotFoundException e) {
                    photo = null;
                    return false;
                }
            }
        });

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(note, new LinearLayout.LayoutParams(-1, -2));
        box.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(box);

        web.loadUrl(ROOT + "index.html");
    }

    /** Ищет программу сотрудника в сети Wi-Fi: спрашивает всех и ждёт ответ «UK-HERE порт номер имя». */
    private final class Finder {
        private final WebView web;
        private volatile boolean busy;

        Finder(WebView web) {
            this.web = web;
        }

        @JavascriptInterface
        public void find() {
            if (busy) return;
            busy = true;
            new Thread(() -> {
                try (DatagramSocket socket = new DatagramSocket()) {
                    socket.setBroadcast(true);
                    socket.setSoTimeout(1500);
                    byte[] ask = "UK-FIND".getBytes(StandardCharsets.UTF_8);
                    for (InetAddress to : everyone()) {
                        try {
                            socket.send(new DatagramPacket(ask, ask.length, to, 8084));
                        } catch (IOException ignored) {
                            // этот адаптер без сети
                        }
                    }
                    DatagramPacket in = new DatagramPacket(new byte[512], 512);
                    socket.receive(in);
                    String[] p = new String(in.getData(), 0, in.getLength(), StandardCharsets.UTF_8).split(" ", 4);
                    if (p.length == 4 && p[0].equals("UK-HERE") && p[1].matches("\\d{1,5}")) {
                        String url = "http://" + in.getAddress().getHostAddress() + ":" + p[1];
                        String call = "Store.found(" + JSONObject.quote(url) + "," + JSONObject.quote(p[2]) + "," + JSONObject.quote(p[3]) + ")";
                        runOnUiThread(() -> web.evaluateJavascript(call, null));
                    }
                } catch (IOException ignored) {
                    // никто не ответил: приложение спросит позже
                } finally {
                    busy = false;
                }
            }).start();
        }

        private List<InetAddress> everyone() throws IOException {
            List<InetAddress> out = new ArrayList<>();
            for (NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!net.isUp() || net.isLoopback()) continue;
                for (InterfaceAddress a : net.getInterfaceAddresses()) if (a.getBroadcast() != null) out.add(a.getBroadcast());
            }
            out.add(InetAddress.getByName("255.255.255.255"));
            return out;
        }
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            // на планшете может не быть телефона
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK_PHOTO || photo == null) return;
        photo.onReceiveValue(result == RESULT_OK && data != null && data.getData() != null ? new Uri[]{data.getData()} : null);
        photo = null;
    }
}
