package com.example.valopedia_v2.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.valopedia_v2.adapter.NewsAdapter;
import com.example.valopedia_v2.constants.StringConstants;
import com.example.valopedia_v2.model.NewsDashboardModel;
import com.example.valopedia_v2.scrapper.NewsDashboardScrapper;
import com.example.valopedia_v2.util.CacheManager;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class NewsFragment extends Fragment {

    private NewsDashboardScrapper newsDashboardScrapper;
    private RecyclerView rvNews;
    private NewsAdapter newsAdapter;
    private ProgressBar pbLoading;
    private LinearLayout llPaginationContainer;
    private final List<NewsDashboardModel> newsList = new ArrayList<>();
    private CacheManager cacheManager;
    private int currentPage = 1;
    private int maxPages = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_news, container, false);

        rvNews = view.findViewById(R.id.rv_news);
        pbLoading = view.findViewById(R.id.pb_news_loading);
        llPaginationContainer = view.findViewById(R.id.ll_pagination_container);

        rvNews.setLayoutManager(new LinearLayoutManager(getContext()));
        newsAdapter = new NewsAdapter(newsList, getContext());
        rvNews.setAdapter(newsAdapter);

        cacheManager = new CacheManager(requireContext());
        newsDashboardScrapper = new NewsDashboardScrapper();

        if (savedInstanceState != null) {
            currentPage = savedInstanceState.getInt("currentPage", 1);
        }

        loadNewsData();

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("currentPage", currentPage);
    }

    private void loadNewsData() {
        String cacheKey = CacheManager.KEY_NEWS_LIST + "_p" + currentPage;
        Type listType = new TypeToken<List<NewsDashboardModel>>() {
        }.getType();
        List<NewsDashboardModel> cachedData = cacheManager.getFromCache(cacheKey, listType, CacheManager.TTL_NEWS);

        if (cachedData != null && !cachedData.isEmpty()) {
            newsList.clear();
            newsList.addAll(cachedData);
            newsAdapter.notifyDataSetChanged();
            pbLoading.setVisibility(View.GONE);
            rvNews.setVisibility(View.VISIBLE);
            // We still need maxPages for the UI, so we might want to cache that too or rescrape
            // For now, let's scrape if we don't know maxPages
            scrapeNews();
        } else {
            scrapeNews();
        }
    }

    private void scrapeNews() {
        pbLoading.setVisibility(View.VISIBLE);
        String url = StringConstants.NEWS_URL_PAGINATED + currentPage;
        newsDashboardScrapper.scrapeNews(url, new NewsDashboardScrapper.ScrapeCallback() {
            @Override
            public void onDataLoaded(List<NewsDashboardModel> loadedNews, int scrapedMaxPages) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        newsList.clear();
                        newsList.addAll(loadedNews);
                        newsAdapter.notifyDataSetChanged();

                        maxPages = scrapedMaxPages;
                        setupPaginationUI();

                        // Save to cache with page-specific key
                        String cacheKey = CacheManager.KEY_NEWS_LIST + "_p" + currentPage;
                        cacheManager.saveToCache(cacheKey, loadedNews);

                        pbLoading.setVisibility(View.GONE);
                        rvNews.setVisibility(View.VISIBLE);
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

        // Previous Button
        if (currentPage > 1) {
            addPaginationButton("<", currentPage - 1, sizeInDp, marginInDp);
        }

        // Show a subset of pages if there are too many
        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(maxPages, startPage + 4);
        if (endPage - startPage < 4) {
            startPage = Math.max(1, endPage - 4);
        }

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

        // Next Button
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
                rvNews.scrollToPosition(0); // Auto-scroll to top
                scrapeNews();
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
