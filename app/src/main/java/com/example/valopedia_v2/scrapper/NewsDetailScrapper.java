package com.example.valopedia_v2.scrapper;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.valopedia_v2.model.NewsDetailModel;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class NewsDetailScrapper {

    public interface DetailScrapeCallback {
        void onDataLoaded(NewsDetailModel newsDetail);
        void onError(String message);
    }

    public void scrapeNewsDetail(String url, DetailScrapeCallback callback) {
        new Thread(() -> {
            try {
                Document doc = Jsoup.connect(url)
                        .userAgent("Mozilla/5.0 (Linux; Android 10; SM-G960U) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/88.0.4324.181 Mobile Safari/537.36")
                        .timeout(15000)
                        .get();

                String title = doc.select(".article-header-title, h1").text().trim();
                
                String date = "";
                String author = "";

                // VLR article header metadata is often in a div after the h1
                // and it contains the author name and the relative date.
                Element headerInfo = doc.select(".article-header").first();
                if (headerInfo != null) {
                    // Title is already taken from h1
                    // The rest of the text in header usually contains author and date
                    String headerText = headerInfo.text().replace(title, "").trim();
                    
                    // author is usually the first part, date is the second (e.g. "jenopelle 1 day ago")
                    // However, let's use specific classes if they exist
                    Element authorEl = headerInfo.select("a[href^='/user/'], .article-header-author").first();
                    if (authorEl != null) {
                        author = authorEl.text().trim();
                    }
                    
                    Element dateEl = headerInfo.select(".ge-text-light, .article-header-date").first();
                    if (dateEl != null) {
                        date = dateEl.text().trim();
                    }
                    
                    // If we still don't have them, try splitting the header text
                    if (author.isEmpty() || date.isEmpty()) {
                        String[] parts = headerText.split("\\s+", 2);
                        if (parts.length > 0 && author.isEmpty()) author = parts[0];
                        if (parts.length > 1 && date.isEmpty()) date = parts[1];
                    }
                }

                // Get the article body and clean it up a bit (keeping basic text structure)
                Element bodyEl = doc.select(".article-body").first();
                String content = (bodyEl != null) ? bodyEl.text().trim() : "No content available.";

                NewsDetailModel detail = NewsDetailModel.builder()
                        .title(title)
                        .date(date)
                        .author(author)
                        .content(content)
                        .build();

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onDataLoaded(detail);
                });

            } catch (Exception e) {
                Log.e("DETAIL_SCRAPPER", "Error: ", e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onError("Failed to load article: " + e.getMessage());
                });
            }
        }).start();
    }
}
