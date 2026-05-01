package com.example.valopedia_v2.scrapper;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.valopedia_v2.model.NewsDashboardModel;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NewsDashboardScrapper {

    public interface ScrapeCallback {
        void onDataLoaded(List<NewsDashboardModel> newsList, int maxPages);

        void onError(String message);
    }

    public void scrapeNews(String url, ScrapeCallback callback) {
        new Thread(() -> {
            try {
                Document doc = Jsoup.connect(url)
                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .timeout(15000)
                        .get();

                Log.i("NEWS_SCRAPPER", "Page Title: " + doc.title());

                Elements items = doc.select("a.wf-module-item, a.news-item, .wf-module-item");
                Log.i("NEWS_SCRAPPER", "Found items count: " + items.size());

                if (!items.isEmpty()) {
                    Log.i("NEWS_SCRAPPER", "First item HTML (full): " + items.get(0).outerHtml());
                }

                List<NewsDashboardModel> results = new ArrayList<>();

                for (Element item : items) {
                    // Try all known title classes
                    Element titleEl = item.select(".wf-module-item-title, .news-item-title, .main-item-title, div[style*='font-weight: 700'], div[style*='font-weight: bold']").first();
                    String title = (titleEl != null) ? titleEl.text().trim() : "";

                    if (title.isEmpty()) {
                        title = item.ownText().trim();
                    }

                    if (title.isEmpty()) continue;

                    String link = item.attr("abs:href");
                    if (link.isEmpty()) {
                        link = item.select("a").attr("abs:href");
                    }

                    String desc = item.select(".wf-module-item-desc, .news-item-desc, .main-item-desc, div[style*='font-size: 13px'], div[style*='font-size:13px']").text().trim();

                    Element metaEl = item.select(".wf-module-item-meta, .news-item-meta, .main-item-meta").first();
                    String meta = (metaEl != null) ? metaEl.text().trim() : item.select(".ge-text-light").text().trim();

                    String date = "";
                    String author = "";

                    // Meta often looks like: "• April 5, 2026 • by jenopelle"
                    if (meta.contains("•")) {
                        String[] metaParts = meta.split("•");
                        for (String part : metaParts) {
                            String cleanPart = part.trim();
                            if (cleanPart.isEmpty()) continue;

                            if (cleanPart.toLowerCase().contains("by ")) {
                                author = cleanPart.replaceFirst("(?i)by ", "").trim();
                            } else {
                                if (date.isEmpty()) date = cleanPart;
                            }
                        }
                    } else if (meta.toLowerCase().contains("by ")) {
                        String[] parts = meta.split("(?i)by ");
                        date = parts[0].trim();
                        if (parts.length > 1) author = parts[1].trim();
                    } else {
                        date = meta;
                    }

                    // Remove the problematic fallback that was picking up meta text as description
                    // We only use explicit description classes now.

                    results.add(NewsDashboardModel.builder()
                            .newsTitle(title)
                            .newsPageRef(link)
                            .newsSummary(desc)
                            .newsDate(date)
                            .newsAuthor(author)
                            .build());
                }

                // Extract max pages
                int maxPages = 1;
                
                // Strategy 1: Look for pagination buttons
                Elements paginationItems = doc.select(".mod-page, .wf-pagination-item, .btn.mod-page");
                for (Element pItem : paginationItems) {
                    String pText = pItem.text().trim();
                    try {
                        String cleaned = pText.replaceAll("[^0-9]", "");
                        if (!cleaned.isEmpty()) {
                            int pNum = Integer.parseInt(cleaned);
                            if (pNum > maxPages) maxPages = pNum;
                        }
                    } catch (NumberFormatException ignored) {}
                }

                // Strategy 2: Look for any links with ?page=
                Elements pageLinks = doc.select("a[href*=\"page=\"]");
                Pattern pattern = Pattern.compile("page=(\\d+)");
                for (Element link : pageLinks) {
                    String href = link.attr("href");
                    Matcher matcher = pattern.matcher(href);
                    if (matcher.find()) {
                        try {
                            int pNum = Integer.parseInt(matcher.group(1));
                            if (pNum > maxPages) maxPages = pNum;
                        } catch (NumberFormatException ignored) {}
                    }
                }

                Log.i("NEWS_SCRAPPER", "scrapeNews: " + results.size() + " items, Max Pages: " + maxPages);

                int finalMaxPages = maxPages;
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onDataLoaded(results, finalMaxPages);
                });

            } catch (Exception e) {
                Log.e("NEWS_SCRAPPER", "Scrape Error: ", e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) callback.onError("Scrape Failed: " + e.getMessage());
                });
            }
        }).start();
    }
}