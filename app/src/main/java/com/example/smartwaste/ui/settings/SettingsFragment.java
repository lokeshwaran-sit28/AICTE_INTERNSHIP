package com.example.smartwaste.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.smartwaste.R;
import com.example.smartwaste.data.remote.ApiClient;
import com.example.smartwaste.data.remote.SocketIOManager;
import com.example.smartwaste.ui.login.LoginActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

public class SettingsFragment extends Fragment {

    private TextInputEditText etApiUrl;
    private MaterialSwitch switchNotifications, switchSimulation;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        prefs = requireActivity().getSharedPreferences("smart_waste_prefs", Context.MODE_PRIVATE);

        etApiUrl = view.findViewById(R.id.et_api_url);
        switchNotifications = view.findViewById(R.id.switch_notifications);
        switchSimulation = view.findViewById(R.id.switch_simulation);

        // Populate fields
        etApiUrl.setText(prefs.getString("api_url", "https://revolution-floyd-sunshine-wto.trycloudflare.com"));
        switchNotifications.setChecked(prefs.getBoolean("enable_push_alerts", true));
        switchSimulation.setChecked(prefs.getBoolean("use_simulation", false));

        // Profile Navigation Click
        MaterialCardView cardProfile = view.findViewById(R.id.card_profile);
        cardProfile.setOnClickListener(v -> Navigation.findNavController(view).navigate(R.id.navigation_profile));

        // Save Button Click
        Button btnSave = view.findViewById(R.id.btn_save_settings);
        btnSave.setOnClickListener(v -> saveConfiguration());

        // Logout Button Click
        Button btnLogout = view.findViewById(R.id.btn_logout);
        btnLogout.setOnClickListener(v -> performLogout());

        return view;
    }

    private void saveConfiguration() {
        String apiUrl = etApiUrl.getText().toString().trim();
        boolean enableAlerts = switchNotifications.isChecked();
        boolean useSim = switchSimulation.isChecked();

        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("api_url", apiUrl);
        editor.putBoolean("enable_push_alerts", enableAlerts);
        editor.putBoolean("use_simulation", useSim);
        editor.apply();

        // Update API Client Address dynamically
        ApiClient.setUseSimulation(useSim);
        ApiClient.updateBaseUrl(apiUrl);

        // Reconnect Socket.IO to the new URL
        SocketIOManager.getInstance().connect(apiUrl);

        Toast.makeText(getContext(), "Configuration saved and network updated", Toast.LENGTH_SHORT).show();
    }

    private void performLogout() {
        SocketIOManager.getInstance().disconnect();

        // Clear Session
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove("remember_me");
        editor.remove("user_email");
        editor.remove("user_name");
        editor.remove("user_role");
        editor.remove("user_zone");
        editor.apply();

        // Redirect to Login Screen
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
