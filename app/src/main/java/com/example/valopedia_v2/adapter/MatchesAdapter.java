package com.example.valopedia_v2.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.valopedia_v2.R;
import com.example.valopedia_v2.model.MatchModel;

import java.util.List;

public class MatchesAdapter extends RecyclerView.Adapter<MatchesAdapter.MatchViewHolder> {

    private final List<MatchModel> matches;
    private final Context context;

    public MatchesAdapter(List<MatchModel> matches, Context context) {
        this.matches = matches;
        this.context = context;
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_match_card, parent, false);
        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        MatchModel match = matches.get(position);

        holder.tvEventName.setText(match.getEventName());
        holder.tvRound.setText(match.getRound());
        holder.tvDateTime.setText(match.getDateTime());
        holder.tvTeamA.setText(match.getTeamA());
        holder.tvTeamACountry.setText(match.getTeamACountry());
        holder.tvTeamB.setText(match.getTeamB());
        holder.tvTeamBCountry.setText(match.getTeamBCountry());

        if ("UPCOMING".equals(match.getStatus())) {
            holder.tvScore.setText("- : -");
            holder.tvStatus.setText("UPCOMING\n" + match.getStatusDetail());
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else if ("LIVE".equals(match.getStatus())) {
            holder.tvScore.setText(match.getScoreA() + " : " + match.getScoreB());
            holder.tvStatus.setText("LIVE");
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_red_dark));
        } else {
            holder.tvScore.setText(match.getScoreA() + " : " + match.getScoreB());
            holder.tvStatus.setText("COMPLETED\n" + match.getStatusDetail());
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.darker_gray));
        }

        Glide.with(context)
                .load(match.getEventLogoUrl())
                .placeholder(R.drawable.bg_spinner)
                .into(holder.ivEventLogo);

        holder.itemView.setOnClickListener(v -> {
            Toast.makeText(context, "Match Page: " + match.getMatchPageRef(), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return matches.size();
    }

    public static class MatchViewHolder extends RecyclerView.ViewHolder {
        TextView tvEventName, tvRound, tvDateTime, tvTeamA, tvTeamACountry, tvTeamB, tvTeamBCountry, tvScore, tvStatus;
        ImageView ivEventLogo;

        public MatchViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventName = itemView.findViewById(R.id.tv_match_event_name);
            tvRound = itemView.findViewById(R.id.tv_match_round);
            tvDateTime = itemView.findViewById(R.id.tv_match_datetime);
            tvTeamA = itemView.findViewById(R.id.tv_team_a);
            tvTeamACountry = itemView.findViewById(R.id.tv_team_a_country);
            tvTeamB = itemView.findViewById(R.id.tv_team_b);
            tvTeamBCountry = itemView.findViewById(R.id.tv_team_b_country);
            tvScore = itemView.findViewById(R.id.tv_match_score);
            tvStatus = itemView.findViewById(R.id.tv_match_status);
            ivEventLogo = itemView.findViewById(R.id.iv_match_event_logo);
        }
    }
}
