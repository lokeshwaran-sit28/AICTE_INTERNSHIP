package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class WeeklyWasteData {
    @SerializedName("days")
    private List<String> days;
    
    @SerializedName("values")
    private List<Float> values;

    public WeeklyWasteData(List<String> days, List<Float> values) {
        this.days = days;
        this.values = values;
    }

    public List<String> getDays() {
        return days;
    }

    public List<Float> getValues() {
        return values;
    }
}
