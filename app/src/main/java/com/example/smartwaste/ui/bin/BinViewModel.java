package com.example.smartwaste.ui.bin;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.repository.WasteRepository;

import java.util.ArrayList;
import java.util.List;

public class BinViewModel extends AndroidViewModel {
    private final WasteRepository repository;
    private final LiveData<List<Bin>> rawBins;
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MutableLiveData<String> statusFilter = new MutableLiveData<>("ALL");
    private final MediatorLiveData<List<Bin>> filteredBins = new MediatorLiveData<>();
    private final LiveData<Boolean> isLoading;
    private final LiveData<String> errorMessage;

    public BinViewModel(@NonNull Application application) {
        super(application);
        this.repository = WasteRepository.getInstance(application);
        this.rawBins = repository.getBins();
        this.isLoading = repository.isLoading();
        this.errorMessage = repository.getError();

        // React when bins list, search queries, or filter status changes
        filteredBins.addSource(rawBins, bins -> applyFilter());
        filteredBins.addSource(searchQuery, query -> applyFilter());
        filteredBins.addSource(statusFilter, filter -> applyFilter());
    }

    public LiveData<List<Bin>> getFilteredBins() {
        return filteredBins;
    }

    public LiveData<Boolean> isLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }

    public void setStatusFilter(String filter) {
        statusFilter.setValue(filter);
    }

    public void refreshData() {
        repository.getBins();
    }

    private void applyFilter() {
        List<Bin> bins = rawBins.getValue();
        String query = searchQuery.getValue();
        String filter = statusFilter.getValue();

        if (bins == null) {
            filteredBins.setValue(new ArrayList<>());
            return;
        }

        List<Bin> results = new ArrayList<>();
        for (Bin bin : bins) {
            boolean matchesSearch = query == null || query.isEmpty() ||
                    bin.getBinId().toLowerCase().contains(query.toLowerCase()) ||
                    bin.getLocation().toLowerCase().contains(query.toLowerCase());

            boolean matchesStatus = filter == null || filter.equalsIgnoreCase("ALL") ||
                    bin.getStatus().equalsIgnoreCase(filter);

            if (matchesSearch && matchesStatus) {
                results.add(bin);
            }
        }
        filteredBins.setValue(results);
    }
}
