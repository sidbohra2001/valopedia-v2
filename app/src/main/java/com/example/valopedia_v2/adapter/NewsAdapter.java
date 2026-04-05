package com.example.valopedia_v2.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.valopedia_v2.R;
import com.example.valopedia_v2.constants.StringConstants;
import com.example.valopedia_v2.fragments.NewsDetailFragment;
import com.example.valopedia_v2.model.NewsDashboardModel;

import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {

    private List<NewsDashboardModel> newsList;
    private Context context;

    public NewsAdapter(List<NewsDashboardModel> newsList, Context context) {
        this.newsList = newsList;
        this.context = context;
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_news_card, parent, false);
        return new NewsViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        NewsDashboardModel news = newsList.get(position);
        holder.tvTitle.setText(news.getNewsTitle());
        holder.tvSummary.setText(news.getNewsSummary());
        holder.tvDate.setText(news.getNewsDate());
        holder.tvAuthor.setText(news.getNewsAuthor());

        holder.itemView.setOnClickListener(v -> {
            if (context instanceof AppCompatActivity) {
                AppCompatActivity activity = (AppCompatActivity) context;
                activity.getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(R.anim.slide_in_up, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_down)
                        .replace(R.id.fragment_container, NewsDetailFragment.newInstance(news.getNewsPageRef()))
                        .addToBackStack(null)
                        .commit();
            } else {
                Toast.makeText(context, news.getNewsPageRef(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return newsList.size();
    }

    public static class NewsViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSummary, tvDate, tvAuthor;

        public NewsViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_news_title);
            tvSummary = itemView.findViewById(R.id.tv_news_summary);
            tvDate = itemView.findViewById(R.id.tv_news_date);
            tvAuthor = itemView.findViewById(R.id.tv_news_author);
        }
    }
}