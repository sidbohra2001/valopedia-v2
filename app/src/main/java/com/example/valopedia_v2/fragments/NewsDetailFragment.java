package com.example.valopedia_v2.fragments;

import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.Fragment;

import com.example.valopedia_v2.R;
import com.example.valopedia_v2.model.NewsDetailModel;
import com.example.valopedia_v2.scrapper.NewsDetailScrapper;
import com.example.valopedia_v2.util.CacheManager;

public class NewsDetailFragment extends Fragment {

    private static final String ARG_URL = "news_url";
    private String newsUrl;
    
    private TextView tvTitle, tvDate, tvAuthor, tvContent;
    private ProgressBar pbLoading;
    private CacheManager cacheManager;

    public static NewsDetailFragment newInstance(String url) {
        NewsDetailFragment fragment = new NewsDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_URL, url);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            newsUrl = getArguments().getString(ARG_URL);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_news_detail, container, false);
        
        tvTitle = view.findViewById(R.id.tv_detail_title);
        tvDate = view.findViewById(R.id.tv_detail_date);
        tvAuthor = view.findViewById(R.id.tv_detail_author);
        tvContent = view.findViewById(R.id.tv_detail_content);
        pbLoading = view.findViewById(R.id.pb_detail_loading);

        cacheManager = new CacheManager(requireContext());
        loadNewsDetail();

        return view;
    }

    private void loadNewsDetail() {
        String cacheKey = CacheManager.KEY_NEWS_DETAIL_PREFIX + newsUrl.hashCode();
        NewsDetailModel cachedData = cacheManager.getFromCache(cacheKey, NewsDetailModel.class, CacheManager.TTL_NEWS_DETAIL);

        if (cachedData != null) {
            displayNewsDetail(cachedData);
        } else {
            scrapeNewsDetail(cacheKey);
        }
    }

    private void scrapeNewsDetail(String cacheKey) {
        pbLoading.setVisibility(View.VISIBLE);
        new NewsDetailScrapper().scrapeNewsDetail(newsUrl, new NewsDetailScrapper.DetailScrapeCallback() {
            @Override
            public void onDataLoaded(NewsDetailModel newsDetail) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        displayNewsDetail(newsDetail);
                        // Cache the detail
                        cacheManager.saveToCache(cacheKey, newsDetail);
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        pbLoading.setVisibility(View.GONE);
                        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void displayNewsDetail(NewsDetailModel newsDetail) {
        tvTitle.setText(newsDetail.getTitle());
        tvDate.setText(newsDetail.getDate());
        tvAuthor.setText(newsDetail.getAuthor());

        if (newsDetail.getContent() != null) {
            tvContent.setText(HtmlCompat.fromHtml(newsDetail.getContent(), HtmlCompat.FROM_HTML_MODE_COMPACT));
            // Make links clickable
            tvContent.setMovementMethod(LinkMovementMethod.getInstance());
        }

        pbLoading.setVisibility(View.GONE);
    }
}
