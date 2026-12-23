package com.example.smartwaste.ui.dashboard;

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
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.model.DashboardStats;
import com.example.smartwaste.data.repository.WasteRepository;
import com.example.smartwaste.ui.alert.AlertAdapter;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import java.util.ArrayList;
import java.util.List;

public class DashboardFragment extends Fragment {

    private DashboardViewModel viewModel;
    private TextView tvTotalBins, tvFullBins, tvOverflowBins, tvAvgFill;
    private PieChart pieChart;
    private AlertAdapter alertAdapter;
    private SwipeRefreshLayout swipeRefresh;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        // UI elements
        tvTotalBins    = view.findViewById(R.id.tv_stat_total_bins);
        tvFullBins     = view.findViewById(R.id.tv_stat_full_bins);
        tvOverflowBins = view.findViewById(R.id.tv_stat_overflow_bins);
        tvAvgFill      = view.findViewById(R.id.tv_stat_avg_fill);
        pieChart       = view.findViewById(R.id.pie_chart_status);

        // Pull-to-refresh
        swipeRefresh = view.findViewById(R.id.swipe_refresh_dashboard);
        swipeRefresh.setColorSchemeColors(
                ContextCompat.getColor(requireContext(), R.color.primary),
                ContextCompat.getColor(requireContext(), R.color.status_green),
                ContextCompat.getColor(requireContext(), R.color.status_yellow));
        swipeRefresh.setOnRefreshListener(() -> {
            viewModel.refreshData();
            Toast.makeText(getContext(), "Refreshing…", Toast.LENGTH_SHORT).show();
        });

        // RecyclerView Setup
        RecyclerView rvAlerts = view.findViewById(R.id.rv_recent_alerts);
        rvAlerts.setLayoutManager(new LinearLayoutManager(getContext()));
        alertAdapter = new AlertAdapter(new AlertAdapter.OnAlertActionListener() {
            @Override
            public void onResolveClick(Alert alert) {
                // Instantly resolve alert
                WasteRepository.getInstance(getContext()).resolveAlert(alert.getId(), success -> {
                    if (success) {
                        Toast.makeText(getContext(), "Alert resolved and bin cleared", Toast.LENGTH_SHORT).show();
                        viewModel.refreshData();
                    } else {
                        Toast.makeText(getContext(), "Failed to resolve alert", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onAlertClick(Alert alert) {
                // Navigate to alert fragment
                Navigation.findNavController(view).navigate(R.id.navigation_alerts);
            }
        });
        rvAlerts.setAdapter(alertAdapter);

        setupPieChart();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        // Observe dashboard counts
        viewModel.getStats().observe(getViewLifecycleOwner(), this::updateDashboardUi);

        // Observe recent alerts
        viewModel.getRecentAlerts().observe(getViewLifecycleOwner(), list -> alertAdapter.setAlerts(list));

        // Periodically refresh data from network repository
        viewModel.refreshData();
    }

    private void updateDashboardUi(DashboardStats stats) {
        if (stats == null) return;
        // Stop refresh spinner once data arrives
        if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        tvTotalBins.setText(String.valueOf(stats.getTotalBins()));
        tvFullBins.setText(String.valueOf(stats.getFullBins()));
        tvOverflowBins.setText(String.valueOf(stats.getOverflowBins()));
        tvAvgFill.setText(stats.getAvgFillLevel() + "%");
        updatePieData(stats);
    }

    private void setupPieChart() {
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(android.R.color.transparent);
        pieChart.setTransparentCircleRadius(61f);
        pieChart.setEntryLabelTextSize(11f);
        pieChart.setEntryLabelColor(ContextCompat.getColor(requireContext(), R.color.black));
    }

    private void updatePieData(DashboardStats stats) {
        int normalCount = stats.getTotalBins() - stats.getFullBins();
        // Warn vs Full
        int warningCount = stats.getFullBins() - stats.getOverflowBins();
        int overflowCount = stats.getOverflowBins();

        if (normalCount < 0) normalCount = 0;
        if (warningCount < 0) warningCount = 0;

        List<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(normalCount, "Normal"));
        entries.add(new PieEntry(warningCount, "Warning"));
        entries.add(new PieEntry(overflowCount, "Full"));

        PieDataSet dataSet = new PieDataSet(entries, "Bin Levels");
        dataSet.setColors(new int[]{
                ContextCompat.getColor(requireContext(), R.color.status_green),
                ContextCompat.getColor(requireContext(), R.color.status_yellow),
                ContextCompat.getColor(requireContext(), R.color.status_red)
        });
        dataSet.setSliceSpace(3f);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.black));

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.invalidate();
    }
}
