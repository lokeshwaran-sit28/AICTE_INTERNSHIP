package com.example.smartwaste.ui.analytics;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.model.BinHistory;
import com.example.smartwaste.data.remote.ApiClient;
import com.example.smartwaste.data.remote.SocketIOManager;
import com.example.smartwaste.utils.NetworkErrorHandler;
import org.json.JSONArray;
import org.json.JSONObject;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// ═══════════════════════════════════════════════════════════════
//  AnalyticsFragment — Real-time history charts from BinSense
//  Fetches: GET /api/history/:binId?range=1h|24h|7d
//  Charts:  Fill % line chart + Distance cm line chart
//  Stats:   Min / Avg / Max fill + reading count
// ═══════════════════════════════════════════════════════════════

public class AnalyticsFragment extends Fragment implements SocketIOManager.SocketIOListener {

    // ── Views ────────────────────────────────────────────────────
    private Spinner      spinnerBin;
    private TabLayout    tabRange;
    private LineChart    chartFill;
    private LineChart    chartDistance;
    private ProgressBar  progressFill, progressDist;
    private TextView     tvNoDataFill, tvNoDataDist;
    private TextView     tvStatMin, tvStatAvg, tvStatMax, tvStatCount;
    private TextView     tvSubtitle;
    private ImageButton  btnRefresh;
    private SwipeRefreshLayout swipeRefresh;

    // ── State ────────────────────────────────────────────────────
    private final List<String> binIds    = new ArrayList<>();
    private final List<String> binLabels = new ArrayList<>();
    private String selectedBinId = "BIN_01";
    private int    selectedLimit = 50;  // 1h→50, 24h→100, 7d→200 readings
    private final int[]    limitMap = {50, 100, 200};
    private final String[] rangeLabels = {"1 Hour", "24 Hours", "7 Days"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);

        // ── Pull to refresh ──────────────────────────────────────
        swipeRefresh = view.findViewById(R.id.swipe_refresh_analytics);
        swipeRefresh.setOnRefreshListener(this::loadBinListThenHistory);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ── Bind views ───────────────────────────────────────────
        spinnerBin    = view.findViewById(R.id.spinner_bin);
        tabRange      = view.findViewById(R.id.tab_range);
        chartFill     = view.findViewById(R.id.chart_fill_history);
        chartDistance = view.findViewById(R.id.chart_distance_history);
        progressFill  = view.findViewById(R.id.progress_fill);
        progressDist  = view.findViewById(R.id.progress_dist);
        tvNoDataFill  = view.findViewById(R.id.tv_no_data_fill);
        tvNoDataDist  = view.findViewById(R.id.tv_no_data_dist);
        tvStatMin     = view.findViewById(R.id.tv_stat_min);
        tvStatAvg     = view.findViewById(R.id.tv_stat_avg);
        tvStatMax     = view.findViewById(R.id.tv_stat_max);
        tvStatCount   = view.findViewById(R.id.tv_stat_count);
        tvSubtitle    = view.findViewById(R.id.tv_analytics_subtitle);
        btnRefresh    = view.findViewById(R.id.btn_refresh_analytics);

        // Refresh button — spin icon and re-fetch
        btnRefresh.setOnClickListener(v -> {
            RotateAnimation rotate = new RotateAnimation(
                    0f, 360f,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f);
            rotate.setDuration(600);
            rotate.setRepeatCount(0);
            btnRefresh.startAnimation(rotate);
            fetchHistory();
        });

        // ── Set up charts (empty until data loads) ───────────────
        setupChartStyle(chartFill,     "Fill Level (%)",     100f, 80f);
        setupChartStyle(chartDistance, "Distance (cm)",      300f, 0f);

        // ── Fetch live bin list from /api/bins for spinner ────────
        loadBinListThenHistory();

        // ── Time range tab listener ──────────────────────────────
        tabRange.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                selectedLimit = limitMap[tab.getPosition()];
                fetchHistory();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    // ── Step 1: Load bin IDs from /api/bins, then show history ───
    private void loadBinListThenHistory() {
        tvSubtitle.setText("Loading bins…");
        ApiClient.getApiService().getBins().enqueue(new Callback<Map<String, Bin>>() {
            @Override
            public void onResponse(Call<Map<String, Bin>> call,
                                   Response<Map<String, Bin>> response) {
                if (!isAdded()) return;
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    binIds.clear();
                    binLabels.clear();
                    for (Map.Entry<String, Bin> e : response.body().entrySet()) {
                        binIds.add(e.getKey());
                        binLabels.add(e.getKey() + " — " + e.getValue().getLocation());
                    }
                    if (binIds.isEmpty()) {
                        binIds.add("BIN_01");
                        binLabels.add("BIN_01");
                    }
                    setupSpinner();
                } else {
                    // Fallback: hardcoded bin list
                    binIds.add("BIN_01"); binIds.add("BIN_02"); binIds.add("BIN_03");
                    binLabels.add("BIN_01"); binLabels.add("BIN_02"); binLabels.add("BIN_03");
                    setupSpinner();
                }
            }
            @Override
            public void onFailure(Call<Map<String, Bin>> call, Throwable t) {
                if (!isAdded()) return;
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                binIds.add("BIN_01"); binIds.add("BIN_02"); binIds.add("BIN_03");
                binLabels.add("BIN_01"); binLabels.add("BIN_02"); binLabels.add("BIN_03");
                setupSpinner();
            }
        });
    }

    // ── Step 2: Populate spinner with real bin IDs ────────────────
    private void setupSpinner() {
        if (!isAdded()) return;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                binLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBin.setAdapter(adapter);

        spinnerBin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                selectedBinId = binIds.get(pos);
                fetchHistory();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Trigger initial load
        selectedBinId = binIds.get(0);
        fetchHistory();

        // Register for real-time Socket.IO events to dynamically update graphs
        SocketIOManager.getInstance().addListener(this);
    }

    // ── Step 3: Fetch history from GET /api/history/:binId?limit= ─
    private void fetchHistory() {
        if (!isAdded()) return;

        // Show loading state
        showLoading(true);
        tvSubtitle.setText("Fetching history for " + selectedBinId + "…");

        ApiClient.getApiService()
                .getBinHistory(selectedBinId, selectedLimit)
                .enqueue(new Callback<List<BinHistory>>() {
                    @Override
                    public void onResponse(Call<List<BinHistory>> call,
                                           Response<List<BinHistory>> response) {
                        if (!isAdded()) return;
                        showLoading(false);
                        if (response.isSuccessful() && response.body() != null
                                && !response.body().isEmpty()) {
                            renderCharts(response.body());
                        } else {
                            showNoData(true);
                            tvSubtitle.setText("No data found for " + selectedBinId);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<BinHistory>> call, Throwable t) {
                        if (!isAdded()) return;
                        showLoading(false);
                        showNoData(true);
                        tvSubtitle.setText("Network error: " + t.getMessage());
                        // Show server not responding popup
                        NetworkErrorHandler.showServerErrorDialog(
                                requireContext(),
                                t.getMessage(),
                                () -> fetchHistory(),      // Retry
                                () -> {                    // Update URL → navigate to Settings
                                    if (getActivity() != null) {
                                        getActivity().getSupportFragmentManager()
                                                .popBackStack();
                                    }
                                }
                        );
                    }
                });
    }

    // ── Step 4: Plot real history data onto charts ────────────────
    private void renderCharts(List<BinHistory> history) {
        // Sort chronologically (oldest → newest)
        Collections.sort(history, (a, b) -> {
            if (a.getTimestamp() == null || b.getTimestamp() == null) return 0;
            return a.getTimestamp().compareTo(b.getTimestamp());
        });

        List<Entry> fillEntries = new ArrayList<>();
        List<Entry> distEntries = new ArrayList<>();
        List<String> labels     = new ArrayList<>();

        int    minFill = Integer.MAX_VALUE, maxFill = 0, sumFill = 0;
        SimpleDateFormat sdfIn  = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
        SimpleDateFormat sdfOut = new SimpleDateFormat("HH:mm", Locale.getDefault());

        for (int i = 0; i < history.size(); i++) {
            BinHistory h = history.get(i);
            float x = i;

            fillEntries.add(new Entry(x, h.getFill()));
            distEntries.add(new Entry(x, (float) h.getDistance()));

            // X-axis label: formatted time
            String label = String.valueOf(i);
            if (h.getTimestamp() != null) {
                try {
                    Date d = sdfIn.parse(h.getTimestamp().substring(0, 19));
                    if (d != null) label = sdfOut.format(d);
                } catch (Exception ignored) {}
            }
            labels.add(label);

            // Stats
            int fill = h.getFill();
            sumFill += fill;
            if (fill < minFill) minFill = fill;
            if (fill > maxFill) maxFill = fill;
        }

        int count  = history.size();
        int avgFill = count > 0 ? sumFill / count : 0;

        // Update stats
        tvStatMin.setText(minFill == Integer.MAX_VALUE ? "--" : minFill + "%");
        tvStatAvg.setText(avgFill + "%");
        tvStatMax.setText(maxFill + "%");
        tvStatCount.setText(String.valueOf(count));
        tvSubtitle.setText(count + " readings for " + selectedBinId);

        // Render fill chart
        applyDataToChart(chartFill, fillEntries, labels,
                "Fill %",
                ContextCompat.getColor(requireContext(), R.color.primary),
                0x4400695C);

        // Render distance chart
        applyDataToChart(chartDistance, distEntries, labels,
                "Distance cm",
                ContextCompat.getColor(requireContext(), R.color.status_yellow),
                0x44F9A825);

        showNoData(false);
    }

    // ── Apply data to a LineChart ─────────────────────────────────
    private void applyDataToChart(LineChart chart, List<Entry> entries,
                                  List<String> labels, String label,
                                  int lineColor, int fillColor) {
        LineDataSet ds = new LineDataSet(entries, label);
        ds.setColor(lineColor);
        ds.setCircleColor(lineColor);
        ds.setLineWidth(2.5f);
        ds.setCircleRadius(3f);
        ds.setDrawCircleHole(false);
        ds.setValueTextSize(0f);       // Hide values on points (too crowded)
        ds.setDrawFilled(true);
        ds.setFillColor(fillColor);
        ds.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        chart.setData(new LineData(ds));
        chart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                int idx = (int) value;
                return (idx >= 0 && idx < labels.size()) ? labels.get(idx) : "";
            }
        });
        // Only show every Nth label to avoid crowding
        chart.getXAxis().setLabelCount(Math.min(6, labels.size()), true);
        chart.animateX(800);
        chart.invalidate();
    }

    // ── Configure chart appearance ────────────────────────────────
    private void setupChartStyle(LineChart chart, String description,
                                  float yMax, float limitLine) {
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-30f);
        xAxis.setTextSize(9f);

        YAxis yAxis = chart.getAxisLeft();
        yAxis.setAxisMinimum(0f);
        yAxis.setAxisMaximum(yMax);
        yAxis.setDrawGridLines(true);
        yAxis.setGridColor(0x22AAAAAA);

        // Danger threshold line (80% for fill, skip for distance)
        if (limitLine > 0f) {
            LimitLine ll = new LimitLine(limitLine, "⚠ Alert");
            ll.setLineColor(0xFFD84315);
            ll.setLineWidth(1.5f);
            ll.setTextColor(0xFFD84315);
            ll.setTextSize(10f);
            yAxis.addLimitLine(ll);
        }
    }

    // ── UI helpers ───────────────────────────────────────────────
    private void showLoading(boolean loading) {
        if (swipeRefresh != null && !loading) {
            swipeRefresh.setRefreshing(false);
        }
        progressFill.setVisibility(loading ? View.VISIBLE : View.GONE);
        progressDist.setVisibility(loading ? View.VISIBLE : View.GONE);
        chartFill.setVisibility(loading ? View.GONE : View.VISIBLE);
        chartDistance.setVisibility(loading ? View.GONE : View.VISIBLE);
        if (loading) {
            tvNoDataFill.setVisibility(View.GONE);
            tvNoDataDist.setVisibility(View.GONE);
        }
    }

    private void showNoData(boolean show) {
        tvNoDataFill.setVisibility(show ? View.VISIBLE : View.GONE);
        tvNoDataDist.setVisibility(show ? View.VISIBLE : View.GONE);
        chartFill.setVisibility(show ? View.GONE : View.VISIBLE);
        chartDistance.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        SocketIOManager.getInstance().removeListener(this);
    }

    @Override
    public void onBinUpdateReceived(JSONObject liveBins) {
        if (!isAdded()) return;
        // If the updated bins contains our selected bin, refresh the chart history
        if (liveBins.has(selectedBinId)) {
            if (getActivity() != null) {
                getActivity().runOnUiThread(this::fetchHistory);
            }
        }
    }

    @Override public void onAlertReceived(JSONObject alert) {}
    @Override public void onAlertHistoryReceived(JSONArray alertLog) {}
    @Override public void onConnectionStatusChanged(boolean connected) {}
}
