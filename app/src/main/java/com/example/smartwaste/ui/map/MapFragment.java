package com.example.smartwaste.ui.map;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smartwaste.R;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.repository.WasteRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

public class MapFragment extends Fragment {

    private static final GeoPoint NANDAMBAKKAM = new GeoPoint(12.9803, 80.0644);
    private MapView mapView;

    private MaterialCardView cardRoutePanel;
    private TextView tvRouteTitle, tvRouteStops, tvRouteNextStop, tvRoutePath;
    private MaterialButton btnShowRoute, btnCollectBin;
    private Polyline routePolyline;
    
    private boolean isRouteVisible = true;
    private final List<Bin> overflowingBins = new ArrayList<>();
    private final List<Bin> currentRouteOrder = new ArrayList<>();
    private boolean isCollector = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Load osmdroid configuration
        Configuration.getInstance().load(requireContext(), PreferenceManager.getDefaultSharedPreferences(requireContext()));
        Configuration.getInstance().setUserAgentValue(requireContext().getPackageName());

        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mapView = view.findViewById(R.id.map);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(15.0);
        mapView.getController().setCenter(NANDAMBAKKAM);

        // Retrieve role for collector routing
        SharedPreferences prefs = requireActivity().getSharedPreferences("smart_waste_prefs", Context.MODE_PRIVATE);
        String role = prefs.getString("user_role", "Supervisor");
        isCollector = "Collector".equalsIgnoreCase(role);

        // Bind overlay controls
        cardRoutePanel = view.findViewById(R.id.card_route_panel);
        tvRouteTitle = view.findViewById(R.id.tv_route_title);
        tvRouteStops = view.findViewById(R.id.tv_route_stops);
        tvRouteNextStop = view.findViewById(R.id.tv_route_next_stop);
        tvRoutePath = view.findViewById(R.id.tv_route_path);
        btnShowRoute = view.findViewById(R.id.btn_show_route);
        btnCollectBin = view.findViewById(R.id.btn_collect_bin);

        // Display route helper panel
        cardRoutePanel.setVisibility(View.VISIBLE);
        if (!isCollector) {
            tvRouteTitle.setText("Collection Planner (Demo)");
        }

        btnShowRoute.setOnClickListener(v -> {
            isRouteVisible = !isRouteVisible;
            btnShowRoute.setText(isRouteVisible ? "Hide Route" : "Show Route");
            if (routePolyline != null) {
                routePolyline.setEnabled(isRouteVisible);
                mapView.invalidate();
            }
        });

        btnCollectBin.setOnClickListener(v -> {
            if (!currentRouteOrder.isEmpty()) {
                Bin nextBin = currentRouteOrder.get(0);
                btnCollectBin.setEnabled(false);
                Toast.makeText(getContext(), "Collecting bin " + nextBin.getBinId() + "...", Toast.LENGTH_SHORT).show();
                WasteRepository.getInstance(requireContext()).emptyBin(nextBin.getBinId(), nextBin.getLocation(), success -> {
                    btnCollectBin.setEnabled(true);
                    if (success) {
                        Toast.makeText(getContext(), "Bin collected successfully!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Failed to empty bin.", Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                Toast.makeText(getContext(), "No overflowing bins to collect!", Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.fab_refresh_map).setOnClickListener(v -> {
            Toast.makeText(getContext(), "Syncing map...", Toast.LENGTH_SHORT).show();
            WasteRepository.getInstance(requireContext()).getBins();
        });

        WasteRepository.getInstance(requireContext())
                .getBins()
                .observe(getViewLifecycleOwner(), this::updateMarkersAndRoute);
    }

    private void updateMarkersAndRoute(List<Bin> bins) {
        if (mapView == null || bins == null) return;
        
        // Clear previous overlays
        mapView.getOverlays().clear();

        // 1. Color-code markers dynamically
        for (Bin bin : bins) {
            GeoPoint pos = new GeoPoint(bin.getLatitude(), bin.getLongitude());
            Marker marker = new Marker(mapView);
            marker.setPosition(pos);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle(bin.getBinId() + " (" + bin.getFill() + "%)");
            marker.setSnippet(bin.getLocation() + "\nStatus: " + bin.getStatus());
            
            Drawable rawIcon = requireContext().getResources().getDrawable(org.osmdroid.library.R.drawable.marker_default, null).mutate();
            int color;
            int fill = bin.getFill();
            if (fill >= 95) {
                color = ContextCompat.getColor(requireContext(), R.color.status_red);
            } else if (fill >= 80) {
                color = ContextCompat.getColor(requireContext(), R.color.status_yellow);
            } else {
                color = ContextCompat.getColor(requireContext(), R.color.status_green);
            }
            rawIcon.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
            marker.setIcon(rawIcon);
            
            mapView.getOverlays().add(marker);
        }

        // 2. Filter Overflowing / Full Bins (fill >= 80)
        overflowingBins.clear();
        currentRouteOrder.clear();
        for (Bin bin : bins) {
            if (bin.getFill() >= 80) {
                overflowingBins.add(bin);
            }
        }

        // 3. Compute TSP Route via Nearest Neighbor starting from center
        if (!overflowingBins.isEmpty()) {
            GeoPoint currentPoint = NANDAMBAKKAM;
            List<Bin> remaining = new ArrayList<>(overflowingBins);
            
            while (!remaining.isEmpty()) {
                Bin nearest = null;
                double minDistance = Double.MAX_VALUE;
                for (Bin bin : remaining) {
                    GeoPoint binPoint = new GeoPoint(bin.getLatitude(), bin.getLongitude());
                    double dist = currentPoint.distanceToAsDouble(binPoint);
                    if (dist < minDistance) {
                        minDistance = dist;
                        nearest = bin;
                    }
                }
                if (nearest != null) {
                    currentRouteOrder.add(nearest);
                    remaining.remove(nearest);
                    currentPoint = new GeoPoint(nearest.getLatitude(), nearest.getLongitude());
                }
            }
        }

        // 4. Draw Route Polyline
        if (!currentRouteOrder.isEmpty()) {
            routePolyline = new Polyline();
            List<GeoPoint> routePoints = new ArrayList<>();
            routePoints.add(NANDAMBAKKAM); // Start point
            for (Bin bin : currentRouteOrder) {
                routePoints.add(new GeoPoint(bin.getLatitude(), bin.getLongitude()));
            }
            routePolyline.setPoints(routePoints);
            routePolyline.setColor(ContextCompat.getColor(requireContext(), R.color.accent));
            routePolyline.setWidth(8.0f);
            routePolyline.setEnabled(isRouteVisible);
            mapView.getOverlays().add(routePolyline);
        }

        // 5. Update UI Controls Card
        if (currentRouteOrder.isEmpty()) {
            tvRouteStops.setText("0 Bins");
            tvRouteNextStop.setText("All bins cleared! No collection needed.");
            tvRoutePath.setText("Route: None");
            btnCollectBin.setEnabled(false);
        } else {
            tvRouteStops.setText(currentRouteOrder.size() + " Bins");
            Bin nextBin = currentRouteOrder.get(0);
            tvRouteNextStop.setText("Next: " + nextBin.getLocation() + " (" + nextBin.getFill() + "%)");
            
            StringBuilder sb = new StringBuilder("Start");
            for (Bin bin : currentRouteOrder) {
                sb.append(" ➔ ").append(bin.getBinId());
            }
            tvRoutePath.setText("Route: " + sb.toString());
            btnCollectBin.setEnabled(true);
        }

        mapView.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mapView.onDetach();
    }
}
