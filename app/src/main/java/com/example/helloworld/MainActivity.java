package com.example.helloworld;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.helloworld.api.ApiClient;
import com.example.helloworld.ui.AddFragment;
import com.example.helloworld.ui.LoginActivity;
import com.example.helloworld.ui.ProfileFragment;
import com.example.helloworld.ui.SettingsFragment;
import com.example.helloworld.ui.StatsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** 主容器：底部导航切换 添加 / 我的 / 统计 / 设置 */
public class MainActivity extends AppCompatActivity {

    private ApiClient api;
    private AddFragment addFragment;
    private ProfileFragment profileFragment;
    private StatsFragment statsFragment;
    private SettingsFragment settingsFragment;
    private Fragment current;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new ApiClient(this);
        if (!api.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        addFragment = new AddFragment();
        profileFragment = new ProfileFragment();
        statsFragment = new StatsFragment();
        settingsFragment = new SettingsFragment();

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_add) switchTab(addFragment);
            else if (id == R.id.nav_profile) switchTab(profileFragment);
            else if (id == R.id.nav_stats) switchTab(statsFragment);
            else if (id == R.id.nav_settings) switchTab(settingsFragment);
            return true;
        });

        switchTab(addFragment);
    }

    private void switchTab(Fragment f) {
        if (current == f) return;
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (current != null) tx.hide(current);
        if (!f.isAdded()) tx.add(R.id.container, f);
        else tx.show(f);
        tx.commit();
        current = f;
    }

    public void doLogout() {
        api.logout();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
