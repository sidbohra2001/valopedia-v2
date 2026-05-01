package com.example.valopedia_v2.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.valopedia_v2.R;
import com.example.valopedia_v2.adapter.MatchesAdapter;
import com.example.valopedia_v2.constants.StringConstants;
import com.example.valopedia_v2.model.MatchModel;
import com.example.valopedia_v2.scrapper.MatchesScrapper;
import com.example.valopedia_v2.util.CacheManager;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class MatchesFragment extends Fragment {

    private RecyclerView rvMatches;
    private MatchesAdapter matchesAdapter;
    private ProgressBar pbLoading;
    private LinearLayout llPaginationContainer;
    private MaterialCardView cvFilterBar;
    private TextView btnSchedule, btnResults;

    private final List<MatchModel> matchesList = new ArrayList<>();
    private MatchesScrapper matchesScrapper;
    private CacheManager cacheManager;

    private int currentPage = 1;
    private int maxPages = 1;
    private boolean isSchedule = true;
    private boolean isFilterVisible = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_matches, container, false);

        rvMatches = view.findViewById(R.id.rv_matches);
        pbLoading = view.findViewById(R.id.pb_matches_loading);
        llPaginationContainer = view.findViewById(R.id.ll_pagination_container_matches);
        cvFilterBar = view.findViewById(R.id.cv_match_filter_bar);
        btnSchedule = view.findViewById(R.id.btn_filter_schedule);
        btnResults = view.findViewById(R.id.btn_filter_results);

        rvMatches.setLayoutManager(new LinearLayoutManager(getContext()));
        matchesAdapter = new MatchesAdapter(matchesList, getContext());
        rvMatches.setAdapter(matchesAdapter);

        matchesScrapper = new MatchesScrapper();
        cacheManager = new CacheManager(requireContext());

        if (savedInstanceState != null) {
            currentPage = savedInstanceState.getInt("currentPage", 1);
            isSchedule = savedInstanceState.getBoolean("isSchedule", true);
        }

        setupFilters();
        setupScrollListener();
        loadMatches();

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("currentPage", currentPage);
        outState.putBoolean("isSchedule", isSchedule);
    }

    private void setupFilters() {
        btnSchedule.setOnClickListener(v -> {
            if (!isSchedule) {
                isSchedule = true;
                currentPage = 1;
                updateFilterUI();
                loadMatches();
            }
        });

        btnResults.setOnClickListener(v -> {
            if (isSchedule) {
                isSchedule = false;
                currentPage = 1;
                updateFilterUI();
                loadMatches();
            }
        });

        updateFilterUI();
    }

    private void updateFilterUI() {
        if (isSchedule) {
            btnSchedule.setTextColor(Color.WHITE);
            btnSchedule.setBackgroundResource(R.drawable.bg_spinner);
            btnResults.setTextColor(ContextCompat.getColor(requireContext(), R.color.grey_400));
            btnResults.setBackgroundColor(Color.TRANSPARENT);
        } else {
            btnResults.setTextColor(Color.WHITE);
            btnResults.setBackgroundResource(R.drawable.bg_spinner);
            btnSchedule.setTextColor(ContextCompat.getColor(requireContext(), R.color.grey_400));
            btnSchedule.setBackgroundColor(Color.TRANSPARENT);
        }
    }

    private void setupScrollListener() {
        rvMatches.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 10 && isFilterVisible) {
                    fadeOutFilter();
                    isFilterVisible = false;
                } else if (dy < -10 && !isFilterVisible) {
                    fadeInFilter();
                    isFilterVisible = true;
                }
            }
        });
    }

    private void fadeInFilter() {
        AlphaAnimation animation = new AlphaAnimation(0.0f, 1.0f);
        animation.setDuration(300);
        cvFilterBar.startAnimation(animation);
        cvFilterBar.setVisibility(View.VISIBLE);
    }

    private void fadeOutFilter() {
        AlphaAnimation animation = new AlphaAnimation(1.0f, 0.0f);
        animation.setDuration(300);
        cvFilterBar.startAnimation(animation);
        cvFilterBar.setVisibility(View.GONE);
    }

    private void loadMatches() {
        String typeKey = isSchedule ? "schedule" : "results";
        String cacheKey = CacheManager.KEY_MATCHES + "_" + typeKey + "_p" + currentPage;
        Type listType = new TypeToken<List<MatchModel>>() {}.getType();
        List<MatchModel> cachedData = cacheManager.getFromCache(cacheKey, listType, CacheManager.TTL_MATCHES);

        if (cachedData != null && !cachedData.isEmpty()) {
            matchesList.clear();
            matchesList.addAll(cachedData);
            matchesAdapter.notifyDataSetChanged();
            pbLoading.setVisibility(View.GONE);
            rvMatches.setVisibility(View.VISIBLE);
            scrapeMatches(); // Update in background
        } else {
            scrapeMatches();
        }
    }

    private void scrapeMatches() {
        pbLoading.setVisibility(View.VISIBLE);
        String baseUrl = isSchedule ? StringConstants.MATCHES_SCHEDULE_URL : StringConstants.MATCHES_RESULTS_URL;
        String url = baseUrl + currentPage;

        matchesScrapper.scrapeMatches(url, new MatchesScrapper.ScrapeCallback() {
            @Override
            public void onDataLoaded(List<MatchModel> loadedMatches, int scrapedMaxPages) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        matchesList.clear();
                        matchesList.addAll(loadedMatches);
                        matchesAdapter.notifyDataSetChanged();

                        maxPages = scrapedMaxPages;
                        setupPaginationUI();

                        String typeKey = isSchedule ? "schedule" : "results";
                        String cacheKey = CacheManager.KEY_MATCHES + "_" + typeKey + "_p" + currentPage;
                        cacheManager.saveToCache(cacheKey, loadedMatches);

                        pbLoading.setVisibility(View.GONE);
                        rvMatches.setVisibility(View.VISIBLE);
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        pbLoading.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void setupPaginationUI() {
        llPaginationContainer.removeAllViews();
        int sizeInDp = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 40, getResources().getDisplayMetrics());
        int marginInDp = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4, getResources().getDisplayMetrics());

        if (currentPage > 1) {
            addPaginationButton("<", currentPage - 1, sizeInDp, marginInDp);
        }

        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(maxPages, startPage + 4);
        if (endPage - startPage < 4) startPage = Math.max(1, endPage - 4);

        if (startPage > 1) {
            addPaginationButton("1", 1, sizeInDp, marginInDp);
            if (startPage > 2) addStaticText("...", marginInDp);
        }

        for (int i = startPage; i <= endPage; i++) {
            addPaginationButton(String.valueOf(i), i, sizeInDp, marginInDp);
        }

        if (endPage < maxPages) {
            if (endPage < maxPages - 1) addStaticText("...", marginInDp);
            addPaginationButton(String.valueOf(maxPages), maxPages, sizeInDp, marginInDp);
        }

        if (currentPage < maxPages) {
            addPaginationButton(">", currentPage + 1, sizeInDp, marginInDp);
        }
    }

    private void addPaginationButton(String text, final int pageNum, int size, int margin) {
        TextView btn = new TextView(getContext());
        btn.setText(text);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.setMargins(margin, 0, margin, 0);
        btn.setLayoutParams(params);
        btn.setGravity(android.view.Gravity.CENTER);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);

        if (pageNum == currentPage && !text.equals("<") && !text.equals(">")) {
            btn.setBackgroundResource(R.drawable.bg_spinner);
            btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.teal_500));
        } else {
            btn.setBackgroundColor(Color.TRANSPARENT);
            btn.setTextColor(Color.WHITE);
        }

        btn.setOnClickListener(v -> {
            if (currentPage != pageNum) {
                currentPage = pageNum;
                rvMatches.scrollToPosition(0);
                scrapeMatches();
            }
        });
        llPaginationContainer.addView(btn);
    }

    private void addStaticText(String text, int margin) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        params.setMargins(margin, 0, margin, 0);
        tv.setLayoutParams(params);
        tv.setGravity(android.view.Gravity.CENTER);
        llPaginationContainer.addView(tv);
    }
}
