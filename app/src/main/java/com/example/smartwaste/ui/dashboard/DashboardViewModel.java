package com.example.smartwaste.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.model.DashboardStats;
import com.example.smartwaste.data.repository.WasteRepository;

import java.util.ArrayList;
import java.util.List;

public class DashboardViewModel extends AndroidViewModel {
    private final WasteRepository repository;
    
    private final LiveData<DashboardStats> stats;
    private final MediatorLiveData<List<Alert>> recentAlerts = new MediatorLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        this.repository = WasteRepository.getInstance(application);
        this.stats = repository.getStats();
        
        // Fetch alerts and filter for top active alerts on dashboard
        recentAlerts.addSource(repository.getAlerts(), alerts -> {
            List<Alert> activeList = new ArrayList<>();
            for (Alert a : alerts) {
                if ("ACTIVE".equalsIgnoreCase(a.getStatus())) {
                    activeList.add(a);
                }
                if (activeList.size() >= 3) break; // Limit to 3 on dashboard
            }
            recentAlerts.setValue(activeList);
        });
    }

    public LiveData<DashboardStats> getStats() {
        return stats;
    }

    public LiveData<List<Alert>> getRecentAlerts() {
        return recentAlerts;
    }

    public void refreshData() {
        repository.getBins();
        repository.getAlerts();
    }
}
