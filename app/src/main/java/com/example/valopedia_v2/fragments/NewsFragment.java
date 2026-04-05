package com.example.valopedia_v2.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
    private List<NewsDashboardModel> newsList = new ArrayList<>();
    private CacheManager cacheManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_news, container, false);

        rvNews = view.findViewById(R.id.rv_news);
        pbLoading = view.findViewById(R.id.pb_news_loading);
        
        rvNews.setLayoutManager(new LinearLayoutManager(getContext()));
        newsAdapter = new NewsAdapter(newsList, getContext());
        rvNews.setAdapter(newsAdapter);

        cacheManager = new CacheManager(requireContext());
        newsDashboardScrapper = new NewsDashboardScrapper();

        loadNewsData();

        return view;
    }

    private void loadNewsData() {
        Type listType = new TypeToken<List<NewsDashboardModel>>() {}.getType();
        List<NewsDashboardModel> cachedData = cacheManager.getFromCache(CacheManager.KEY_NEWS_LIST, listType, CacheManager.TTL_NEWS);

        if (cachedData != null && !cachedData.isEmpty()) {
            newsList.clear();
            newsList.addAll(cachedData);
            newsAdapter.notifyDataSetChanged();
            pbLoading.setVisibility(View.GONE);
            rvNews.setVisibility(View.VISIBLE);
        } else {
            scrapeNews();
        }
    }

    private void scrapeNews() {
        pbLoading.setVisibility(View.VISIBLE);
        newsDashboardScrapper.scrapeNews(StringConstants.BASE_URL + StringConstants.NEWS_URI, new NewsDashboardScrapper.ScrapeCallback() {
            @Override
            public void onDataLoaded(List<NewsDashboardModel> loadedNews) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        newsList.clear();
                        newsList.addAll(loadedNews);
                        newsAdapter.notifyDataSetChanged();
                        
                        // Save to cache
                        cacheManager.saveToCache(CacheManager.KEY_NEWS_LIST, loadedNews);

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
                    });
                }
            }
        });
    }
}
