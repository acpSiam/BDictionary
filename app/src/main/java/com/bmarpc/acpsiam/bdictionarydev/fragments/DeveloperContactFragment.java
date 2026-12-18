package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.otherclasses.MyMethods;
import com.google.android.material.button.MaterialButton;

public class DeveloperContactFragment extends Fragment {
    public DeveloperContactFragment() {
        super(R.layout.fragment_developer_contact);
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        bind(view.findViewById(R.id.website_button), "https://acpsiam.top");
        bind(view.findViewById(R.id.github_button), "https://github.com/acpSiam");
        bind(view.findViewById(R.id.email_button), "mailto:acpsiam@gmail.com");
    }

    private void bind(MaterialButton button, String address) {
        boolean email = address.startsWith("mailto:");
        String display = address.substring(email ? "mailto:".length() : "https://".length());
        button.setText(display);
        button.setOnClickListener(v -> {
            Intent intent = new Intent(email ? Intent.ACTION_SENDTO : Intent.ACTION_VIEW, Uri.parse(address));
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(requireContext(), R.string.contact_unavailable, Toast.LENGTH_SHORT).show();
            }
        });
        button.setOnLongClickListener(v -> {
            MyMethods.copyToClipboard(requireContext(), email ? display : address);
            return true;
        });
    }
}
