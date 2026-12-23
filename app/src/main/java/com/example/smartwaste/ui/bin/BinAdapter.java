package com.example.smartwaste.ui.bin;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Bin;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class BinAdapter extends RecyclerView.Adapter<BinAdapter.BinViewHolder> {

    private final List<Bin> binList = new ArrayList<>();
    private final OnBinClickListener listener;

    public interface OnBinClickListener {
        void onBinClick(Bin bin);
    }

    public BinAdapter(OnBinClickListener listener) {
        this.listener = listener;
    }

    public void setBins(List<Bin> newBins) {
        binList.clear();
        if (newBins != null) {
            binList.addAll(newBins);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BinViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bin, parent, false);
        return new BinViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BinViewHolder holder, int position) {
        holder.bind(binList.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return binList.size();
    }

    static class BinViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvId;
        private final TextView tvLocation;
        private final TextView tvPercentage;
        private final TextView tvStatus;
        private final TextView tvUpdated;
        private final LinearProgressIndicator progressIndicator;

        public BinViewHolder(@NonNull View itemView) {
            super(itemView);
            tvId = itemView.findViewById(R.id.tv_bin_id);
            tvLocation = itemView.findViewById(R.id.tv_bin_location);
            tvPercentage = itemView.findViewById(R.id.tv_bin_percentage);
            tvStatus = itemView.findViewById(R.id.tv_bin_status);
            tvUpdated = itemView.findViewById(R.id.tv_bin_updated);
            progressIndicator = itemView.findViewById(R.id.progress_bin_fill);
        }

        public void bind(final Bin bin, final OnBinClickListener clickListener) {
            Context context = itemView.getContext();
            tvId.setText("Bin ID: " + bin.getBinId());
            tvLocation.setText(bin.getLocation());
            tvPercentage.setText(bin.getFill() + "% (" + bin.getDistance() + " cm)");
            tvUpdated.setText("Last updated: " + bin.getLastUpdated());

            int fill = bin.getFill();
            progressIndicator.setProgress(fill);

            // Determine status colors based on limits
            int color;
            int tint;
            String statusText;

            if (fill >= 80) {
                color = ContextCompat.getColor(context, R.color.status_red);
                tint = ContextCompat.getColor(context, R.color.tint_red);
                statusText = fill >= 95 ? "OVERFLOW" : "FULL";
            } else if (fill >= 50) {
                color = ContextCompat.getColor(context, R.color.status_yellow);
                tint = ContextCompat.getColor(context, R.color.tint_yellow);
                statusText = "WARNING";
            } else {
                color = ContextCompat.getColor(context, R.color.status_green);
                tint = ContextCompat.getColor(context, R.color.tint_green);
                statusText = "NORMAL";
            }

            tvStatus.setText(statusText);
            tvStatus.setTextColor(color);
            tvStatus.setBackgroundTintList(ColorStateList.valueOf(tint));
            progressIndicator.setIndicatorColor(color);

            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onBinClick(bin);
                }
            });
        }
    }
}
