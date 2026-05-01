package com.example.valopedia_v2.scrapper;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.valopedia_v2.model.MatchModel;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MatchesScrapper {

    public interface ScrapeCallback {
        void onDataLoaded(List<MatchModel> matches, int maxPages);
        void onError(String message);
    }

    public void scrapeMatches(String url, ScrapeCallback callback) {
        new Thread(() -> {
            try {
                Document doc = Jsoup.connect(url)
                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                        .timeout(15000)
                        .get();

                List<MatchModel> matches = new ArrayList<>();
                Elements dayContainers = doc.select(".wf-label.mod-large, .wf-card");

                String currentDate = "";

                for (Element element : doc.select(".wf-label.mod-large, a.wf-module-item")) {
                    if (element.hasClass("wf-label")) {
                        currentDate = element.text().trim();
                    } else if (element.hasClass("wf-module-item")) {
                        try {
                            String time = element.select(".match-item-time").text().trim();
                            String event = element.select(".match-item-event").text().trim();
                            String round = element.select(".match-item-event-series").text().trim();
                            
                            // Event logo
                            String eventLogo = element.select(".match-item-icon img").attr("abs:src");
                            if (eventLogo.isEmpty()) {
                                eventLogo = element.select("img").first() != null ? element.select("img").first().attr("abs:src") : "";
                            }

                            // Teams and Scores
                            Elements teams = element.select(".match-item-vs-team");
                            String teamA = "", teamB = "", teamACountry = "", teamBCountry = "";
                            String scoreA = "-", scoreB = "-";

                            if (teams.size() >= 2) {
                                Element tA = teams.get(0);
                                teamA = tA.select(".match-item-vs-team-name").text().trim();
                                teamACountry = tA.select("i.flag").attr("class").replace("flag", "").replace("mod-", "").trim().toUpperCase();
                                
                                Element tB = teams.get(1);
                                teamB = tB.select(".match-item-vs-team-name").text().trim();
                                teamBCountry = tB.select("i.flag").attr("class").replace("flag", "").replace("mod-", "").trim().toUpperCase();
                            }

                            Elements scores = element.select(".match-item-vs-team-score");
                            if (scores.size() >= 2) {
                                scoreA = scores.get(0).text().trim();
                                scoreB = scores.get(1).text().trim();
                            }

                            // Status
                            String statusText = element.select(".match-item-eta").text().trim();
                            String status = "UPCOMING";
                            String statusDetail = statusText;

                            if (statusText.toLowerCase().contains("live")) {
                                status = "LIVE";
                            } else if (url.contains("results")) {
                                status = "COMPLETED";
                            }

                            matches.add(MatchModel.builder()
                                    .eventName(event)
                                    .round(round)
                                    .dateTime(currentDate + " " + time)
                                    .teamA(teamA)
                                    .teamACountry(teamACountry)
                                    .teamB(teamB)
                                    .teamBCountry(teamBCountry)
                                    .scoreA(scoreA)
                                    .scoreB(scoreB)
                                    .status(status)
                                    .statusDetail(statusDetail)
                                    .eventLogoUrl(eventLogo)
                                    .matchPageRef(element.attr("abs:href"))
                                    .build());
                        } catch (Exception e) {
                            Log.e("MATCH_SCRAPPER", "Error parsing match item", e);
                        }
                    }
                }

                // Max Pages
                int maxPages = 1;
                Elements paginationItems = doc.select(".mod-page, .wf-pagination-item, .btn.mod-page");
                for (Element pItem : paginationItems) {
                    try {
                        String pText = pItem.text().trim().replaceAll("[^0-9]", "");
                        if (!pText.isEmpty()) {
                            maxPages = Math.max(maxPages, Integer.parseInt(pText));
                        }
                    } catch (NumberFormatException ignored) {}
                }
                
                // Fallback for page links
                Elements pageLinks = doc.select("a[href*=\"page=\"]");
                Pattern pattern = Pattern.compile("page=(\\d+)");
                for (Element link : pageLinks) {
                    Matcher matcher = pattern.matcher(link.attr("href"));
                    if (matcher.find()) {
                        try {
                            maxPages = Math.max(maxPages, Integer.parseInt(matcher.group(1)));
                        } catch (NumberFormatException ignored) {}
                    }
                }

                int finalMaxPages = maxPages;
                new Handler(Looper.getMainLooper()).post(() -> callback.onDataLoaded(matches, finalMaxPages));

            } catch (Exception e) {
                Log.e("MATCH_SCRAPPER", "Scrape Error", e);
                new Handler(Looper.getMainLooper()).post(() -> callback.onError(e.getMessage()));
            }
        }).start();
    }
}
