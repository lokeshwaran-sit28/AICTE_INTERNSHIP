package com.example.smartwaste.ui.alert;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Alert;

import java.util.ArrayList;
import java.util.List;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertViewHolder> {

    private final List<Alert> alertList = new ArrayList<>();
    private final OnAlertActionListener actionListener;

    public interface OnAlertActionListener {
        void onResolveClick(Alert alert);
        void onAlertClick(Alert alert);
    }

    public AlertAdapter(OnAlertActionListener actionListener) {
        this.actionListener = actionListener;
    }

    public void setAlerts(List<Alert> newAlerts) {
        alertList.clear();
        if (newAlerts != null) {
            alertList.addAll(newAlerts);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false);
        return new AlertViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        holder.bind(alertList.get(position), actionListener);
    }

    @Override
    public int getItemCount() {
        return alertList.size();
    }

    static class AlertViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvPriority;
        private final TextView tvTime;
        private final TextView tvMessage;
        private final TextView tvWorker;
        private final Button btnResolve;

        public AlertViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPriority = itemView.findViewById(R.id.tv_alert_priority);
            tvTime = itemView.findViewById(R.id.tv_alert_time);
            tvMessage = itemView.findViewById(R.id.tv_alert_message);
            tvWorker = itemView.findViewById(R.id.tv_assigned_worker);
            btnResolve = itemView.findViewById(R.id.btn_resolve);
        }

        public void bind(final Alert alert, final OnAlertActionListener listener) {
            Context context = itemView.getContext();
            tvTime.setText(alert.getTimestamp());
            tvMessage.setText(alert.getMessage());
            tvWorker.setText(alert.getAssignedWorker());

            String priority = alert.getPriority();
            tvPriority.setText(priority);

            // Style by priority
            int color;
            int tint;
            if ("CRITICAL".equalsIgnoreCase(priority)) {
                color = ContextCompat.getColor(context, R.color.status_red);
                tint = ContextCompat.getColor(context, R.color.tint_red);
            } else if ("WARNING".equalsIgnoreCase(priority)) {
                color = ContextCompat.getColor(context, R.color.status_yellow);
                tint = ContextCompat.getColor(context, R.color.tint_yellow);
            } else {
                color = ContextCompat.getColor(context, R.color.primary);
                tint = ContextCompat.getColor(context, R.color.primary_light);
            }

            tvPriority.setTextColor(color);
            tvPriority.setBackgroundTintList(ColorStateList.valueOf(tint));

            // Hide/Show Resolve button based on status
            if ("ACTIVE".equalsIgnoreCase(alert.getStatus())) {
                btnResolve.setVisibility(View.VISIBLE);
                btnResolve.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onResolveClick(alert);
                    }
                });
            } else {
                btnResolve.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAlertClick(alert);
                }
            });
        }
    }
}
