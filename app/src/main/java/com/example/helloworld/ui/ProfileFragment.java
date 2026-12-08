package com.example.helloworld.ui;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.helloworld.R;
import com.example.helloworld.api.ApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

/** 我的：个人统计 + 销售记录列表（含删除） */
public class ProfileFragment extends Fragment {

    private ApiClient api;
    private LinearLayout list;
    private TextView tvUser, tvSales, tvQty, tvRevenue, tvItems;
    private ProgressDialog pd;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_profile, container, false);
        api = new ApiClient(requireContext());

        tvUser = v.findViewById(R.id.tvUser);
        tvSales = v.findViewById(R.id.tvSales);
        tvQty = v.findViewById(R.id.tvQty);
        tvRevenue = v.findViewById(R.id.tvRevenue);
        tvItems = v.findViewById(R.id.tvItems);
        list = v.findViewById(R.id.list);
        tvUser.setText(api.getUsername());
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
                JSONObject data = api.getMySales();
                JSONObject stats = ApiClient.object(data, "stats");
                JSONArray sales = ApiClient.array(data, "sales");
                requireActivity().runOnUiThread(() -> {
                    dismiss();
                    tvSales.setText(String.valueOf(stats.optInt("total_sales", 0)));
                    tvQty.setText(String.valueOf(stats.optInt("total_quantity", 0)));
                    tvRevenue.setText("¥" + String.format("%.2f", stats.optDouble("total_revenue", 0)));
                    tvItems.setText(String.valueOf(stats.optInt("unique_items", 0)));
                    renderSales(sales);
                });
            } catch (ApiClient.ApiException e) {
                requireActivity().runOnUiThread(() -> { dismiss(); toast(e.getMessage()); });
            }
        }).start();
    }

    private void renderSales(JSONArray sales) {
        list.removeAllViews();
        if (sales.length() == 0) {
            TextView tv = new TextView(requireContext());
            tv.setText("暂无义卖记录");
            tv.setTextColor(0xFF9CA3AF);
            tv.setPadding(0, 40, 0, 40);
            list.addView(tv);
            return;
        }
        for (int i = 0; i < sales.length(); i++) {
            JSONObject s = sales.optJSONObject(i);
            if (s == null) continue;
            list.addView(buildSaleRow(s));
        }
    }

    private View buildSaleRow(JSONObject s) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 12);
        card.setLayoutParams(lp);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);

        String name = s.optString("item_name", "");
        int qty = s.optInt("quantity", 0);
        double price = s.optDouble("price", 0);
        double total = s.optDouble("total_price", qty * price);
        String buyer = s.optString("buyer_name", "");
        String created = s.optString("created_at", "");
        String img = s.optString("image_url", "");

        TextView title = new TextView(requireContext());
        title.setText(name + "  ×" + qty);
        title.setTextSize(16);
        title.setTextColor(0xFF1F2937);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(title);

        TextView meta = new TextView(requireContext());
        meta.setText("单价 ¥" + String.format("%.2f", price) + "   合计 ¥" + String.format("%.2f", total));
        meta.setTextSize(13);
        meta.setTextColor(0xFF6B7280);
        meta.setPadding(0, dp(4), 0, 0);
        card.addView(meta);

        TextView sub = new TextView(requireContext());
        sub.setText("买家：" + (buyer.isEmpty() ? "-" : buyer) + "   " + created);
        sub.setTextSize(12);
        sub.setTextColor(0xFF9CA3AF);
        sub.setPadding(0, dp(2), 0, 0);
        card.addView(sub);

        if (img != null && !img.isEmpty()) {
            android.widget.ImageView iv = new android.widget.ImageView(requireContext());
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(120), dp(120)));
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            iv.setPadding(0, dp(8), 0, 0);
            Glide.with(ProfileFragment.this).load(img).placeholder(android.R.drawable.ic_menu_gallery).into(iv);
            card.addView(iv);
        }

        TextView del = new TextView(requireContext());
        del.setText("删除这条记录");
        del.setTextSize(13);
        del.setTextColor(0xFFDC2626);
        del.setPadding(0, dp(10), 0, 0);
        del.setOnClickListener(x -> confirmDelete(s.optInt("id", 0)));
        card.addView(del);
        return card;
    }

    private void confirmDelete(int id) {
        if (id <= 0) { toast("记录ID无效"); return; }
        new AlertDialog.Builder(requireContext())
                .setTitle("确认删除")
                .setMessage("确定要删除这条义卖记录吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> delete(id))
                .show();
    }

    private void delete(int id) {
        pd = ProgressDialog.show(requireContext(), "", "删除中…", true, false);
        new Thread(() -> {
            try {
                api.deleteSale(id);
                requireActivity().runOnUiThread(() -> { dismiss(); toast("删除成功"); load(); });
            } catch (ApiClient.ApiException e) {
                requireActivity().runOnUiThread(() -> { dismiss(); toast(e.getMessage()); });
            }
        }).start();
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
