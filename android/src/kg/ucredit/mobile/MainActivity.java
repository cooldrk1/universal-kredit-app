package kg.ucredit.mobile;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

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
        getWindow().setStatusBarColor(0xFFEE7D16);

        TextView note = new TextView(this);
        note.setText("Учебное демо. Не вводите настоящие данные");
        note.setTextSize(12);
        note.setTextColor(0xFFFFFFFF);
        note.setBackgroundColor(0xFF0F3F86);
        note.setGravity(Gravity.CENTER);
        note.setPadding(8, 10, 8, 10);

        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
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
