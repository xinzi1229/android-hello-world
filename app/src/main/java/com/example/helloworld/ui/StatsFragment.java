package com.example.helloworld.ui;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.helloworld.R;
import com.example.helloworld.api.ApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

/** 全局统计：总体 / 今日 / 分类 / 热门 */
public class StatsFragment extends Fragment {

    private ApiClient api;
    private ProgressDialog pd;
    private TextView tSales, tQty, tRevenue, tItems, tUsers;
    private TextView tTodaySales, tTodayQty, tTodayRevenue;
    private LinearLayout categoryList, topList;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_stats, container, false);
        api = new ApiClient(requireContext());
        tSales = v.findViewById(R.id.tSales);
        tQty = v.findViewById(R.id.tQty);
        tRevenue = v.findViewById(R.id.tRevenue);
        tItems = v.findViewById(R.id.tItems);
        tUsers = v.findViewById(R.id.tUsers);
        tTodaySales = v.findViewById(R.id.tTodaySales);
        tTodayQty = v.findViewById(R.id.tTodayQty);
        tTodayRevenue = v.findViewById(R.id.tTodayRevenue);
        categoryList = v.findViewById(R.id.categoryList);
        topList = v.findViewById(R.id.topList);
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        pd = ProgressDialog.show(requireContext(), "", "加载中…", true, false);
        new Thread(() -> {
            try {
                JSONObject data = api.getStats();
                JSONObject s = ApiClient.object(data, "stats");
                JSONArray cats = ApiClient.array(data, "categoryStats");
                JSONArray tops = ApiClient.array(data, "topItems");
                requireActivity().runOnUiThread(() -> {
                    dismiss();
                    tSales.setText(String.valueOf(s.optInt("total_sales", 0)));
                    tQty.setText(String.valueOf(s.optInt("total_quantity", 0)));
                    tRevenue.setText("¥" + String.format("%.2f", s.optDouble("total_revenue", 0)));
                    tItems.setText(String.valueOf(s.optInt("unique_items", 0)));
                    tUsers.setText(String.valueOf(s.optInt("total_users", 0)));
                    tTodaySales.setText(String.valueOf(s.optInt("today_sales", 0)));
                    tTodayQty.setText(String.valueOf(s.optInt("today_quantity", 0)));
                    tTodayRevenue.setText("¥" + String.format("%.2f", s.optDouble("today_revenue", 0)));
                    renderCategories(cats);
                    renderTops(tops);
                });
            } catch (ApiClient.ApiException e) {
                requireActivity().runOnUiThread(() -> { dismiss(); toast(e.getMessage()); });
            }
        }).start();
    }

    private void renderCategories(JSONArray cats) {
        categoryList.removeAllViews();
        if (cats.length() == 0) {
            categoryList.addView(empty("暂无数据"));
            return;
        }
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (c == null) continue;
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundResource(R.drawable.bg_card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 8);
            row.setLayoutParams(lp);
            int p = dp(12);
            row.setPadding(p, p, p, p);

            TextView name = new TextView(requireContext());
            name.setText(c.optString("item_name", ""));
            name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f));
            name.setTextSize(14);
            name.setTextColor(0xFF1F2937);
            row.addView(name);

            TextView qty = new TextView(requireContext());
            qty.setText("×" + c.optInt("total_quantity", 0));
            qty.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            qty.setTextSize(13);
            qty.setTextColor(0xFF6B7280);
            row.addView(qty);

            TextView rev = new TextView(requireContext());
            rev.setText("¥" + String.format("%.2f", c.optDouble("total_revenue", 0)));
            rev.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));
            rev.setTextSize(14);
            rev.setTextColor(0xFF059669);
            row.addView(rev);

            categoryList.addView(row);
        }
    }

    private void renderTops(JSONArray tops) {
        topList.removeAllViews();
        if (tops.length() == 0) {
            topList.addView(empty("暂无数据"));
            return;
        }
        for (int i = 0; i < tops.length(); i++) {
            JSONObject t = tops.optJSONObject(i);
            if (t == null) continue;
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundResource(R.drawable.bg_card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 8);
            row.setLayoutParams(lp);
            int p = dp(12);
            row.setPadding(p, p, p, p);

            TextView rank = new TextView(requireContext());
            rank.setText("#" + (i + 1));
            rank.setTextSize(16);
            rank.setTypeface(null, android.graphics.Typeface.BOLD);
            rank.setTextColor(0xFF9CA3AF);
            rank.setPadding(0, 0, dp(12), 0);
            row.addView(rank);

            LinearLayout info = new LinearLayout(requireContext());
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView name = new TextView(requireContext());
            name.setText(t.optString("item_name", ""));
            name.setTextSize(14);
            name.setTextColor(0xFF1F2937);
            info.addView(name);
            TextView sub = new TextView(requireContext());
            sub.setText("销量 " + t.optInt("total_quantity", 0) + " | 笔数 " + t.optInt("sales_count", 0));
            sub.setTextSize(11);
            sub.setTextColor(0xFF9CA3AF);
            info.addView(sub);
            row.addView(info);

            TextView rev = new TextView(requireContext());
            rev.setText("¥" + String.format("%.2f", t.optDouble("total_revenue", 0)));
            rev.setTextSize(15);
            rev.setTextColor(0xFF10B981);
            rev.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(rev);

            topList.addView(row);
        }
    }

    private TextView empty(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(0xFF9CA3AF);
        tv.setPadding(0, dp(20), 0, dp(20));
        return tv;
    }

    private void dismiss() {
        if (pd != null && pd.isShowing()) { try { pd.dismiss(); } catch (Exception ignored) {} }
    }

    private void toast(String msg) {
        if (isAdded()) Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
