package com.example.systemwebview;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.systemwebview.utils.ClipboardHelper;

import java.util.Date;

public class TokenDialog {
    private TokenDialog() {
    }

    public static AlertDialog showTokenDialog(Context context, String token, String status) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_token_panel, null);

        TextView tokenTextView = view.findViewById(R.id.tv_oauth_token_content);
        String content = token + "\n\n---\nStatus: " + status + "\nUpdated: "
            + new Date(TokenManager.getInstance().getTokenUpdateTime());
        tokenTextView.setText(content);

        builder.setView(view);
        AlertDialog dialog = builder.create();
        dialog.show();

        Button copyButton = view.findViewById(R.id.btn_copy_token);
        Button closeButton = view.findViewById(R.id.btn_close);

        copyButton.setOnClickListener(v -> {
            ClipboardHelper.copyToClipboard(context, "OAuth Token", token);
            Toast.makeText(context, R.string.copy_success, Toast.LENGTH_SHORT).show();
        });

        closeButton.setOnClickListener(v -> dialog.dismiss());
        dialog.setCanceledOnTouchOutside(true);

        return dialog;
    }

    public static AlertDialog showTokenDialog(Context context, String token) {
        return showTokenDialog(context, token, TokenManager.getInstance().getTokenStatus());
    }
}
