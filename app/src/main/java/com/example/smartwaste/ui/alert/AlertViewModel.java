package com.example.smartwaste.ui.alert;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.repository.WasteRepository;

import java.util.ArrayList;
import java.util.List;

public class AlertViewModel extends AndroidViewModel {
    private final WasteRepository repository;
    private final LiveData<List<Alert>> rawAlerts;
    private final MutableLiveData<String> statusFilter = new MutableLiveData<>("ACTIVE");
    private final MediatorLiveData<List<Alert>> filteredAlerts = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> actionProgress = new MutableLiveData<>(false);
    private final LiveData<Boolean> isLoading;
    private final LiveData<String> errorMessage;

    public AlertViewModel(@NonNull Application application) {
        super(application);
        this.repository = WasteRepository.getInstance(application);
        this.rawAlerts = repository.getAlerts();
        this.isLoading = repository.isLoading();
        this.errorMessage = repository.getError();

        filteredAlerts.addSource(rawAlerts, alerts -> applyFilter());
        filteredAlerts.addSource(statusFilter, filter -> applyFilter());
    }

    public LiveData<List<Alert>> getFilteredAlerts() {
        return filteredAlerts;
    }

    public LiveData<Boolean> isLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Boolean> getActionProgress() {
        return actionProgress;
    }

    public void setStatusFilter(String filter) {
        statusFilter.setValue(filter);
    }

    public void refreshData() {
        repository.getAlerts();
    }

    public void resolveAlert(String alertId, WasteRepository.SimpleCallback callback) {
        actionProgress.setValue(true);
        repository.resolveAlert(alertId, success -> {
            actionProgress.postValue(false);
            callback.onComplete(success);
        });
    }

    private void applyFilter() {
        List<Alert> alerts = rawAlerts.getValue();
        String filter = statusFilter.getValue();

        if (alerts == null) {
            filteredAlerts.setValue(new ArrayList<>());
            return;
        }

        List<Alert> results = new ArrayList<>();
        for (Alert a : alerts) {
            if (a.getStatus().equalsIgnoreCase(filter)) {
                results.add(a);
            }
        }
        filteredAlerts.setValue(results);
    }
}
