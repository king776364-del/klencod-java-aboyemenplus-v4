package com.aboyemen.plus;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.io.IOException;
import okhttp3.*;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {
    private static final String URL = "https://ozsygiphmvnrdysgcmpy.supabase.co/auth/v1/";
    private static final String KEY = "sb_publishable_nym7S82DROuArYsK0_zWFA_5ErdLDJs";
    private final OkHttpClient http = new OkHttpClient();
    private final int teal = Color.rgb(11, 128, 116);
    private LinearLayout box;

    private interface Done { void ok(JSONObject res); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(20), dp(28), dp(20), dp(28));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);

        text("أبو يمن بلس", 26);
        text("تسجيل الدخول", 15);
        EditText email = field("البريد الإلكتروني", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = field("كلمة المرور", InputType.TYPE_TEXT_VARIATION_PASSWORD);
        button("دخول", () -> send("token?grant_type=password", body("email", value(email), "password", value(pass)), this::save));
        button("إنشاء حساب جديد", () -> send("signup", body("email", value(email), "password", value(pass)), res -> {
            if (res.has("access_token")) save(res); else toast("تم الطلب. راجع بريدك لتأكيد الحساب");
        }));
        button("إرسال رمز إلى البريد", () -> {
            JSONObject data = body("email", value(email));
            send("otp", data, res -> toast("تم الإرسال، راجع بريدك"));
        });
        EditText emailCode = field("رمز البريد", InputType.TYPE_CLASS_NUMBER);
        button("تأكيد رمز البريد", () -> send("verify", body("type", "email", "email", value(email), "token", value(emailCode)), this::save));
        text("أو الدخول برقم الهاتف", 14);
        EditText phone = field("+9677XXXXXXXX", InputType.TYPE_CLASS_PHONE);
        button("إرسال رمز التحقق", () -> send("otp", body("phone", value(phone)), res -> toast("تم إرسال الرمز")));
        EditText code = field("رمز التحقق", InputType.TYPE_CLASS_NUMBER);
        button("تأكيد الرمز", () -> send("verify", body("type", "sms", "phone", value(phone), "token", value(code)), this::save));
    }

    private JSONObject body(String... pairs) {
        JSONObject o = new JSONObject();
        try { for (int i = 0; i < pairs.length; i += 2) o.put(pairs[i], pairs[i + 1]); } catch (Exception ignored) { }
        return o;
    }

    private void send(String path, JSONObject data, Done done) {
        Request req = new Request.Builder().url(URL + path).header("apikey", KEY)
            .post(RequestBody.create(data.toString(), MediaType.parse("application/json"))).build();
        http.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { runOnUiThread(() -> toast("تعذر الاتصال بالإنترنت")); }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String raw = response.body().string();
                boolean success = response.isSuccessful();
                runOnUiThread(() -> {
                    try {
                        JSONObject res = new JSONObject(raw.isEmpty() ? "{}" : raw);
                        if (success) done.ok(res);
                        else toast("فشل الطلب: " + res.optString("msg", res.optString("error_description", raw)));
                    } catch (Exception e) { toast("رد غير متوقع من الخادم"); }
                });
            }
        });
    }

    private void save(JSONObject res) {
        if (!res.has("access_token")) { toast("لم يكتمل تسجيل الدخول"); return; }
        getSharedPreferences("auth", MODE_PRIVATE).edit()
            .putString("access", res.optString("access_token"))
            .putString("refresh", res.optString("refresh_token")).apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void text(String t, int size) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(size); v.setTextColor(teal);
        v.setGravity(android.view.Gravity.CENTER); v.setPadding(0, dp(10), 0, dp(10));
        box.addView(v);
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setSingleLine(true);
        e.setInputType(type == InputType.TYPE_CLASS_PHONE || type == InputType.TYPE_CLASS_NUMBER ? type : InputType.TYPE_CLASS_TEXT | type);
        box.addView(e, params());
        return e;
    }

    private void button(String t, Runnable action) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));
        b.setOnClickListener(v -> action.run());
        box.addView(b, params());
    }

    private LinearLayout.LayoutParams params() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        return p;
    }
    private String value(EditText e) { return e.getText().toString().trim(); }
    private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
