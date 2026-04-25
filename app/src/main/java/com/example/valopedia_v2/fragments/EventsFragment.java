package com.example.valopedia_v2.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.valopedia_v2.R;
import com.example.valopedia_v2.adapter.EventsAdapter;
import com.example.valopedia_v2.constants.StringConstants;
import com.example.valopedia_v2.model.EventModel;
import com.example.valopedia_v2.scrapper.EventsScrapper;
import com.example.valopedia_v2.util.CacheManager;

import java.util.ArrayList;
import java.util.List;

public class EventsFragment extends Fragment {

    private RecyclerView rvEvents;
    private EventsAdapter adapter;
    private List<EventModel> allEvents = new ArrayList<>();
    private final List<EventModel> filteredEvents = new ArrayList<>();

    private Spinner spinnerTier, spinnerRegion;
    private CardView cvFilterBar;
    private TextView btnOngoing, btnUpcoming, btnCompleted;
    private ProgressBar pbLoading;
    private SwipeRefreshLayout swipeRefreshLayout;

    private String selectedStatus = "ONGOING";
    private String selectedTier = "ALL";
    private String selectedRegion = "ALL";
    private boolean isInitializing = true;

    private CacheManager cacheManager;

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("selectedStatus", selectedStatus);
        outState.putString("selectedTier", selectedTier);
        outState.putString("selectedRegion", selectedRegion);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_events, container, false);

        if (savedInstanceState != null) {
            selectedStatus = savedInstanceState.getString("selectedStatus", "ONGOING");
            selectedTier = savedInstanceState.getString("selectedTier", "ALL");
            selectedRegion = savedInstanceState.getString("selectedRegion", "ALL");
        }

        rvEvents = view.findViewById(R.id.rv_events);
        spinnerTier = view.findViewById(R.id.spinner_tier);
        spinnerRegion = view.findViewById(R.id.spinner_region);
        cvFilterBar = view.findViewById(R.id.cv_filter_bar);
        btnOngoing = view.findViewById(R.id.btn_filter_ongoing);
        btnUpcoming = view.findViewById(R.id.btn_filter_upcoming);
        btnCompleted = view.findViewById(R.id.btn_filter_completed);
        pbLoading = view.findViewById(R.id.pb_events_loading);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_events);

        setupRecyclerView();
        setupFilterBar();
        setupScrollListener();

        cacheManager = new CacheManager(requireContext());
        setupSpinners();
        setupSwipeRefresh();
        loadEvents();

        isInitializing = false;
        return view;
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(() -> {
            Log.d("EVENTS_FRAGMENT", "Manual refresh triggered");
            cacheManager.clearCache();
            scrapeEvents();
        });
        swipeRefreshLayout.setColorSchemeResources(R.color.teal_500, R.color.orange_300);
        swipeRefreshLayout.setProgressBackgroundColorSchemeResource(R.color.grey_900);
    }

    private void setupRecyclerView() {
        adapter = new EventsAdapter(new ArrayList<>(), requireContext(), event -> {
            Log.d("EVENTS_FRAGMENT", "Event clicked: " + event.getName());
            // TODO: Navigate to event details
            Toast.makeText(getContext(), "Opening: " + event.getName(), Toast.LENGTH_SHORT).show();
        });
        rvEvents.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvEvents.setAdapter(adapter);
    }

    private void setupSpinners() {
        ArrayAdapter<CharSequence> tierAdapter = ArrayAdapter.createFromResource(requireContext(),
                R.array.tiers_array, android.R.layout.simple_spinner_item);
        tierAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTier.setAdapter(tierAdapter);

        ArrayAdapter<CharSequence> regionAdapter = ArrayAdapter.createFromResource(requireContext(),
                R.array.regions_array, android.R.layout.simple_spinner_item);
        regionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRegion.setAdapter(regionAdapter);
        
        // Ensure white text on rotation/init
        spinnerTier.post(() -> {
            View v = spinnerTier.getSelectedView();
            if (v instanceof TextView) ((TextView) v).setTextColor(Color.WHITE);
        });
        spinnerRegion.post(() -> {
            View v = spinnerRegion.getSelectedView();
            if (v instanceof TextView) ((TextView) v).setTextColor(Color.WHITE);
        });

        // Set spinner selections based on restored state
        spinnerTier.setSelection(getSpinnerIndex(spinnerTier, selectedTier));
        spinnerRegion.setSelection(getSpinnerIndex(spinnerRegion, selectedRegion));

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isInitializing) return;
                
                selectedTier = spinnerTier.getSelectedItem().toString();
                selectedRegion = spinnerRegion.getSelectedItem().toString();

                // Clear cache and rescrape when query filters change
                cacheManager.clearCache();
                scrapeEvents();

                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(Color.WHITE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerTier.setOnItemSelectedListener(listener);
        spinnerRegion.setOnItemSelectedListener(listener);
    }

    private int getSpinnerIndex(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equalsIgnoreCase(value)) {
                return i;
            }
        }
        return 0;
    }

    private void setupFilterBar() {
        View.OnClickListener statusListener = v -> {
            int id = v.getId();
            resetFilterButtons();
            if (id == R.id.btn_filter_ongoing) {
                selectedStatus = "ONGOING";
            } else if (id == R.id.btn_filter_upcoming) {
                selectedStatus = "UPCOMING";
            } else if (id == R.id.btn_filter_completed) {
                selectedStatus = "COMPLETED";
            }
            updateStatusUI();
            applyFilters();
        };

        btnOngoing.setOnClickListener(statusListener);
        btnUpcoming.setOnClickListener(statusListener);
        btnCompleted.setOnClickListener(statusListener);

        updateStatusUI();
    }

    private void resetFilterButtons() {
        int grey = getResources().getColor(R.color.grey_400, null);
        btnOngoing.setTextColor(grey);
        btnUpcoming.setTextColor(grey);
        btnCompleted.setTextColor(grey);
    }

    private void setupScrollListener() {
        rvEvents.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 10 && cvFilterBar.getVisibility() == View.VISIBLE) {
                    cvFilterBar.animate().alpha(0f).setDuration(200).withEndAction(() -> cvFilterBar.setVisibility(View.GONE)).start();
                } else if (dy < -10 && cvFilterBar.getVisibility() != View.VISIBLE) {
                    cvFilterBar.setVisibility(View.VISIBLE);
                    cvFilterBar.setAlpha(0f);
                    cvFilterBar.animate().alpha(1f).setDuration(200).start();
                }
            }
        });
    }

    private void loadEvents() {
        Log.d("EVENTS_FRAGMENT", "loadEvents called");
        String cacheKey = CacheManager.KEY_EVENTS;
        List<EventModel> cachedData = cacheManager.getFromCache(cacheKey,
                new com.google.gson.reflect.TypeToken<List<EventModel>>() {
                }.getType(),
                CacheManager.TTL_EVENTS);

        if (cachedData != null && !cachedData.isEmpty()) {
            Log.d("EVENTS_FRAGMENT", "Found cached data: " + cachedData.size());
            allEvents = cachedData;
            applyFilters();
        } else {
            Log.d("EVENTS_FRAGMENT", "No cache, scraping...");
            scrapeEvents();
        }
    }

    private void autoSelectStatus() {
        if (allEvents.isEmpty()) return;

        boolean hasOngoing = allEvents.stream().anyMatch(e -> e.getStatus().equalsIgnoreCase("ONGOING"));
        if (!hasOngoing) {
            boolean hasUpcoming = allEvents.stream().anyMatch(e -> e.getStatus().equalsIgnoreCase("UPCOMING"));
            if (hasUpcoming) {
                selectedStatus = "UPCOMING";
            } else {
                selectedStatus = "COMPLETED";
            }
            updateStatusUI();
        }
    }

    private void updateStatusUI() {
        resetFilterButtons();
        if (selectedStatus.equals("ONGOING")) btnOngoing.setTextColor(Color.WHITE);
        else if (selectedStatus.equals("UPCOMING")) btnUpcoming.setTextColor(Color.WHITE);
        else if (selectedStatus.equals("COMPLETED")) btnCompleted.setTextColor(Color.WHITE);
    }

    private void scrapeEvents() {
        pbLoading.setVisibility(View.VISIBLE);

        String tierCode = mapTierToCode(selectedTier);
        String regionCode = mapRegionToCode(selectedRegion);

        Log.d("EVENTS_FRAGMENT", "scrapeEvents: tier=" + tierCode + ", region=" + regionCode);

        new EventsScrapper().scrapeEvents(tierCode, regionCode, new EventsScrapper.EventsCallback() {
            @Override
            public void onDataLoaded(List<EventModel> events) {
                Log.d("EVENTS_FRAGMENT", "onDataLoaded: Received " + events.size() + " events");
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        allEvents = events;
                        cacheManager.saveToCache(CacheManager.KEY_EVENTS, allEvents);
                        autoSelectStatus();
                        applyFilters();
                        pbLoading.setVisibility(View.GONE);
                        swipeRefreshLayout.setRefreshing(false);
                    });
                }
            }

            @Override
            public void onError(String message) {
                Log.e("EVENTS_FRAGMENT", "onError: " + message);
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        pbLoading.setVisibility(View.GONE);
                        swipeRefreshLayout.setRefreshing(false);
                        Toast.makeText(getContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void applyFilters() {
        Log.d("EVENTS_FRAGMENT", "applyFilters: status=" + selectedStatus);
        List<EventModel> newList = new ArrayList<>();
        for (EventModel event : allEvents) {
            if (event.getStatus().equalsIgnoreCase(selectedStatus)) {
                newList.add(event);
            }
        }
        Log.d("EVENTS_FRAGMENT", "Filtered events count: " + newList.size());
        adapter.updateList(newList);
    }

    private String mapTierToCode(String tier) {
        switch (tier) {
            case "VCT":
                return StringConstants.TIER_VCT;
            case "VCL":
                return StringConstants.TIER_VCL;
            case "T3":
                return StringConstants.TIER_T3;
            case "GC":
                return StringConstants.TIER_GC;
            case "CG":
                return StringConstants.TIER_CG;
            case "OFFSEASON":
                return StringConstants.TIER_OFFSEASON;
            default:
                return StringConstants.TIER_ALL;
        }
    }

    private String mapRegionToCode(String region) {
        switch (region) {
            case "AMER":
                return StringConstants.REGION_AMER;
            case "EMEA":
                return StringConstants.REGION_EMEA;
            case "PAC":
                return StringConstants.REGION_PAC;
            case "CN":
                return StringConstants.REGION_CN;
            default:
                return StringConstants.REGION_ALL;
        }
    }
}
