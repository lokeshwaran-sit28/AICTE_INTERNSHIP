package com.example.smartwaste.ui.alert;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Alert;
import com.google.android.material.chip.Chip;

public class AlertFragment extends Fragment implements AlertAdapter.OnAlertActionListener {

    private AlertViewModel viewModel;
    private AlertAdapter adapter;
    private TextView tvNoAlerts;
    private SwipeRefreshLayout swipeRefresh;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_alerts, container, false);

        tvNoAlerts = view.findViewById(R.id.tv_no_alerts);
        RecyclerView rvAlerts = view.findViewById(R.id.rv_alerts);
        rvAlerts.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AlertAdapter(this);
        rvAlerts.setAdapter(adapter);

        // Setup Pull-to-Refresh
        swipeRefresh = view.findViewById(R.id.swipe_refresh_alerts);
        swipeRefresh.setColorSchemeColors(
                ContextCompat.getColor(requireContext(), R.color.primary),
                ContextCompat.getColor(requireContext(), R.color.status_green),
                ContextCompat.getColor(requireContext(), R.color.status_yellow));
        swipeRefresh.setOnRefreshListener(() -> viewModel.refreshData());

        // Chip selection logic
        Chip chipActive = view.findViewById(R.id.chip_active);
        Chip chipResolved = view.findViewById(R.id.chip_resolved);

        chipActive.setOnClickListener(v -> viewModel.setStatusFilter("ACTIVE"));
        chipResolved.setOnClickListener(v -> viewModel.setStatusFilter("RESOLVED"));

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AlertViewModel.class);

        viewModel.getFilteredAlerts().observe(getViewLifecycleOwner(), list -> {
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
            if (list == null || list.isEmpty()) {
                tvNoAlerts.setVisibility(View.VISIBLE);
                adapter.setAlerts(null);
            } else {
                tvNoAlerts.setVisibility(View.GONE);
                adapter.setAlerts(list);
            }
        });

        // Observe loading state
        viewModel.isLoading().observe(getViewLifecycleOwner(), loading -> {
            if (swipeRefresh != null) {
                swipeRefresh.setRefreshing(loading);
            }
        });

        // Observe error messages
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(getContext(), error, Toast.LENGTH_LONG).show();
            }
        });

        viewModel.refreshData();
    }

    @Override
    public void onResolveClick(Alert alert) {
        viewModel.resolveAlert(alert.getId(), success -> {
            if (success) {
                Toast.makeText(getContext(), "Alert marked as Resolved.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Failed to resolve alert.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onAlertClick(Alert alert) {
        Toast.makeText(getContext(), "Alert: " + alert.getMessage(), Toast.LENGTH_SHORT).show();
    }
}
