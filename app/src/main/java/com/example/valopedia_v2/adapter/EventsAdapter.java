package com.example.valopedia_v2.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.valopedia_v2.R;
import com.example.valopedia_v2.model.EventModel;

import java.util.ArrayList;
import java.util.List;

public class EventsAdapter extends RecyclerView.Adapter<EventsAdapter.EventViewHolder> {

    public interface OnEventClickListener {
        void onEventClick(EventModel event);
    }

    private final List<EventModel> events;
    private final Context context;
    private final OnEventClickListener listener;

    public EventsAdapter(List<EventModel> events, Context context, OnEventClickListener listener) {
        this.events = events;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        EventModel event = events.get(position);

        holder.tvName.setText(event.getName());
        holder.tvStatus.setText(event.getStatus());
        holder.tvPrize.setText(event.getPrizePool());
        holder.tvDates.setText(event.getDates());
        holder.tvRegion.setText(event.getRegion());

        // Region flag mapping
        String region = event.getRegion().toLowerCase();
        holder.ivRegionFlag.setVisibility(View.VISIBLE);
        holder.ivRegionFlag.setColorFilter(null); // Clear color filter if using actual flags
        
        if (region.contains("amer")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_mapmode);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.contains("emea") || region.contains("euro")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_myplaces);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.contains("pac") || region.contains("asia") || region.contains("sea") || region.contains("oce")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_compass);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.contains("cn") || region.contains("china")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_directions);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.equals("br")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_gallery);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.equals("kr")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_agenda);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else if (region.equals("jp")) {
            holder.ivRegionFlag.setImageResource(android.R.drawable.ic_menu_camera);
            holder.ivRegionFlag.setColorFilter(Color.WHITE);
        } else {
            holder.ivRegionFlag.setVisibility(View.GONE);
        }

        // Set status color
        if ("ONGOING".equalsIgnoreCase(event.getStatus())) {
            holder.tvStatus.setTextColor(Color.GREEN);
        } else if ("UPCOMING".equalsIgnoreCase(event.getStatus())) {
            holder.tvStatus.setTextColor(context.getColor(R.color.orange_300));
        } else {
            holder.tvStatus.setTextColor(context.getColor(R.color.grey_400));
        }

        if (event.getLogoUrl() != null && !event.getLogoUrl().isEmpty()) {
            Glide.with(context)
                    .load(event.getLogoUrl())
                    .placeholder(R.drawable.bg_fragment_curved)
                    .into(holder.ivLogo);
        } else {
            holder.ivLogo.setImageResource(R.drawable.bg_fragment_curved);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventClick(event);
            }
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public void updateList(List<EventModel> newList) {
        List<EventModel> oldList = new ArrayList<>(this.events);
        List<EventModel> newItems = new ArrayList<>(newList);

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldList.size();
            }

            @Override
            public int getNewListSize() {
                return newItems.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldList.get(oldItemPosition).getEventUrl().equals(newItems.get(newItemPosition).getEventUrl());
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                EventModel oldEvent = oldList.get(oldItemPosition);
                EventModel newEvent = newItems.get(newItemPosition);
                return oldEvent.getName().equals(newEvent.getName()) &&
                        oldEvent.getStatus().equals(newEvent.getStatus()) &&
                        oldEvent.getDates().equals(newEvent.getDates()) &&
                        oldEvent.getRegion().equals(newEvent.getRegion());
            }
        });

        this.events.clear();
        this.events.addAll(newItems);
        diffResult.dispatchUpdatesTo(this);
    }

    public static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvStatus, tvPrize, tvDates, tvRegion;
        ImageView ivLogo, ivRegionFlag;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_event_name);
            tvStatus = itemView.findViewById(R.id.tv_event_status);
            tvPrize = itemView.findViewById(R.id.tv_event_prize);
            tvDates = itemView.findViewById(R.id.tv_event_dates);
            tvRegion = itemView.findViewById(R.id.tv_event_region);
            ivLogo = itemView.findViewById(R.id.iv_event_logo);
            ivRegionFlag = itemView.findViewById(R.id.iv_event_region_flag);
        }
    }
}
