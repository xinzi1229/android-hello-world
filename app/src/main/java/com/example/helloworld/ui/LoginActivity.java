package com.example.helloworld.ui;

import androidx.appcompat.app.AppCompatActivity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.helloworld.MainActivity;
import com.example.helloworld.R;
import com.example.helloworld.api.ApiClient;

/** 登录 / 注册页 */
public class LoginActivity extends AppCompatActivity {

    private ApiClient api;
    private EditText etUser, etPass;
    private Button btnLogin, btnRegister;
    private TextView tvTip;
    private ProgressDialog pd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        api = new ApiClient(this);
        if (api.isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        etUser = findViewById(R.id.etUser);
        etPass = findViewById(R.id.etPass);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        tvTip = findViewById(R.id.tvTip);

        btnLogin.setOnClickListener(v -> doAuth(true));
        btnRegister.setOnClickListener(v -> doAuth(false));
        tvTip.setOnClickListener(v -> {
            boolean toRegister = btnRegister.getVisibility() == View.GONE;
            btnRegister.setVisibility(toRegister ? View.VISIBLE : View.GONE);
            tvTip.setText(toRegister ? "已有账号？点此登录" : "没有账号？点此注册");
        });
    }

    private void doAuth(boolean login) {
        String u = etUser.getText().toString().trim();
        String p = etPass.getText().toString().trim();
        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "请输入用户名和密码", Toast.LENGTH_SHORT).show();
            return;
        }
        pd = ProgressDialog.show(this, "", login ? "登录中…" : "注册中…", true, false);
        new Thread(() -> {
            try {
                if (login) api.login(u, p); else api.register(u, p);
                runOnUiThread(() -> {
                    dismiss();
                    Toast.makeText(this, login ? "登录成功" : "注册成功", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                });
            } catch (ApiClient.ApiException e) {
                runOnUiThread(() -> {
                    dismiss();
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void dismiss() {
        if (pd != null && pd.isShowing()) { try { pd.dismiss(); } catch (Exception ignored) {} }
    }
}
