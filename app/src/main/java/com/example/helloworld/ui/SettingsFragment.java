package com.example.helloworld.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.helloworld.MainActivity;
import com.example.helloworld.R;
import com.example.helloworld.api.ApiClient;

/** 设置：API 地址 + 退出登录 */
public class SettingsFragment extends Fragment {

    private ApiClient api;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);
        api = new ApiClient(requireContext());

        TextView tvUrl = v.findViewById(R.id.tvUrl);
        TextView tvUser = v.findViewById(R.id.tvUser);
        tvUrl.setText(api.getBaseUrl());
        tvUser.setText(api.getUsername());

        v.findViewById(R.id.btnEditUrl).setOnClickListener(x -> showUrlDialog(tvUrl));
        v.findViewById(R.id.btnReset).setOnClickListener(x -> {
            api.setBaseUrl(ApiClient.DEFAULT_BASE_URL);
            tvUrl.setText(api.getBaseUrl());
            Toast.makeText(requireContext(), "已恢复默认地址", Toast.LENGTH_SHORT).show();
        });
        v.findViewById(R.id.btnLogout).setOnClickListener(x ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("退出登录")
                        .setMessage("确定要退出吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("退出", (d, w) -> {
                            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).doLogout();
                        }).show()
        );
        return v;
    }

    private void showUrlDialog(TextView tvUrl) {
        EditText et = new EditText(requireContext());
        et.setText(api.getBaseUrl());
        new AlertDialog.Builder(requireContext())
                .setTitle("后台 API 地址")
                .setMessage("填写根地址，不含 /api，例如 https://yimai.aicoat.top")
                .setView(et)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    String url = et.getText().toString().trim();
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        Toast.makeText(requireContext(), "地址需以 http:// 或 https:// 开头", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    api.setBaseUrl(url);
                    tvUrl.setText(api.getBaseUrl());
                    Toast.makeText(requireContext(), "已保存", Toast.LENGTH_SHORT).show();
                }).show();
    }
}
