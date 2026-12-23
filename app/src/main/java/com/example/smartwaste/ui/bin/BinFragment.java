package com.example.smartwaste.ui.bin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Bin;

public class BinFragment extends Fragment implements BinAdapter.OnBinClickListener {

    private BinViewModel viewModel;
    private BinAdapter adapter;
    private TextView tvEmpty;
    private SwipeRefreshLayout swipeRefresh;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_bins, container, false);

        tvEmpty = view.findViewById(R.id.tv_empty);

        // Pull-to-refresh
        swipeRefresh = view.findViewById(R.id.swipe_refresh_bins);
        swipeRefresh.setColorSchemeColors(
                ContextCompat.getColor(requireContext(), R.color.primary),
                ContextCompat.getColor(requireContext(), R.color.status_green),
                ContextCompat.getColor(requireContext(), R.color.status_yellow));
        swipeRefresh.setOnRefreshListener(() -> viewModel.refreshData());

        RecyclerView rvBins = view.findViewById(R.id.rv_bins);
        rvBins.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new BinAdapter(this);
        rvBins.setAdapter(adapter);

        // Setup Pull-to-Refresh
        swipeRefresh = view.findViewById(R.id.swipe_refresh_bins);
        swipeRefresh.setOnRefreshListener(() -> viewModel.refreshData());

        // Setup SearchView
        SearchView searchView = view.findViewById(R.id.search_view);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                viewModel.setSearchQuery(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                viewModel.setSearchQuery(newText);
                return true;
            }
        });

        // Setup Filter Spinner
        Spinner spinner = view.findViewById(R.id.spinner_filter);
        String[] filters = {"All Bins", "Normal", "Warning", "Overflow"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, filters);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = filters[position];
                if (position == 0) {
                    viewModel.setStatusFilter("ALL");
                } else if (position == 1) {
                    viewModel.setStatusFilter("NORMAL");
                } else if (position == 2) {
                    viewModel.setStatusFilter("WARNING");
                } else if (position == 3) {
                    viewModel.setStatusFilter("OVERFLOW");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BinViewModel.class);

        // Observe bins lists
        viewModel.getFilteredBins().observe(getViewLifecycleOwner(), list -> {
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
            if (list == null || list.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                adapter.setBins(null);
            } else {
                tvEmpty.setVisibility(View.GONE);
                adapter.setBins(list);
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
    public void onBinClick(Bin bin) {
        Toast.makeText(getContext(), "Bin " + bin.getBinId() + " is at " + bin.getFill() + "% capacity", Toast.LENGTH_SHORT).show();
    }
}
