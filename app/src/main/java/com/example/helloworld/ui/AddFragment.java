package com.example.helloworld.ui;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.helloworld.R;
import com.example.helloworld.api.ApiClient;

/** 添加义卖记录 */
public class AddFragment extends Fragment {

    private ApiClient api;
    private EditText etName, etQty, etPrice, etBuyer;
    private TextView tvTotal;
    private ImageView ivPreview;
    private String imageUrl = null;
    private ProgressDialog pd;
    private boolean uploading = false;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) uploadImage(uri);
            });

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_add, container, false);
        api = new ApiClient(requireContext());

        etName = v.findViewById(R.id.etName);
        etQty = v.findViewById(R.id.etQty);
        etPrice = v.findViewById(R.id.etPrice);
        etBuyer = v.findViewById(R.id.etBuyer);
        tvTotal = v.findViewById(R.id.tvTotal);
        ivPreview = v.findViewById(R.id.ivPreview);
        Button btnPick = v.findViewById(R.id.btnPick);
        Button btnSubmit = v.findViewById(R.id.btnSubmit);

        TextWatcher calc = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { calculateTotal(); }
        };
        etQty.addTextChangedListener(calc);
        etPrice.addTextChangedListener(calc);
        etQty.setText("1");
        calculateTotal();

        btnPick.setOnClickListener(x -> pickImage.launch("image/*"));
        btnSubmit.setOnClickListener(x -> submit());
        return v;
    }

    private void calculateTotal() {
        try {
            double q = Double.parseDouble(etQty.getText().toString().trim());
            double p = Double.parseDouble(etPrice.getText().toString().trim());
            tvTotal.setText("¥" + String.format("%.2f", q * p));
        } catch (Exception e) {
            tvTotal.setText("¥0.00");
        }
    }

    private void uploadImage(Uri uri) {
        uploading = true;
        pd = ProgressDialog.show(requireContext(), "", "图片上传中…", true, false);
        new Thread(() -> {
            try {
                String url = api.uploadImage(requireContext(), uri);
                requireActivity().runOnUiThread(() -> {
                    imageUrl = url;
                    Glide.with(AddFragment.this).load(url).placeholder(android.R.drawable.ic_menu_gallery).into(ivPreview);
                    toast("图片上传成功");
                });
            } catch (ApiClient.ApiException e) {
                requireActivity().runOnUiThread(() -> toast(e.getMessage()));
            } finally {
                requireActivity().runOnUiThread(() -> {
                    uploading = false;
                    if (pd != null && pd.isShowing()) { try { pd.dismiss(); } catch (Exception ignored) {} }
                });
            }
        }).start();
    }

    private void submit() {
        if (uploading) { toast("图片正在上传中，请稍候"); return; }
        String name = etName.getText().toString().trim();
        String qtyS = etQty.getText().toString().trim();
        String priceS = etPrice.getText().toString().trim();
        String buyer = etBuyer.getText().toString().trim();
        if (name.isEmpty() || qtyS.isEmpty() || priceS.isEmpty()) {
            toast("请填写物品名称、数量和单价");
            return;
        }
        int qty;
        double price;
        try {
            qty = Integer.parseInt(qtyS);
            price = Double.parseDouble(priceS);
        } catch (NumberFormatException e) {
            toast("数量或单价格式不正确");
            return;
        }
        pd = ProgressDialog.show(requireContext(), "", "提交中…", true, false);
        new Thread(() -> {
            try {
                api.addSale(name, qty, price, buyer, imageUrl);
                requireActivity().runOnUiThread(() -> {
                    dismiss();
                    toast("义卖记录添加成功！");
                    etName.setText("");
                    etQty.setText("1");
                    etPrice.setText("");
                    etBuyer.setText("");
                    imageUrl = null;
                    ivPreview.setImageResource(android.R.drawable.ic_menu_add);
                    calculateTotal();
                });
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
}
