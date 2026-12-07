package com.example.forwardsms;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {

    private final List<ForwardLog> logs = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    public void setLogs(List<ForwardLog> newLogs) {
        logs.clear();
        if (newLogs != null) {
            logs.addAll(newLogs);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        ForwardLog log = logs.get(position);
        Context ctx = holder.itemView.getContext();

        if (log.isSuccess()) {
            holder.statusBadge.setText(R.string.log_status_sent);
            holder.statusBadge.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_sent_bg));
            holder.statusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_sent_text));
        } else {
            holder.statusBadge.setText(R.string.log_status_failed);
            holder.statusBadge.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_failed_bg));
            holder.statusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_failed_text));
        }

        holder.timeText.setText(dateFormat.format(new Date(log.getTimestamp())));
        holder.routeText.setText(ctx.getString(R.string.log_route_format, log.getSender(), log.getRecipient()));
        holder.messageText.setText(log.getMessage());

        if (log.getDetail() != null && !log.getDetail().trim().isEmpty()) {
            holder.detailText.setVisibility(View.VISIBLE);
            holder.detailText.setText(log.getDetail());
        } else {
            holder.detailText.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return logs.size();
    }

    static final class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView statusBadge;
        final TextView timeText;
        final TextView routeText;
        final TextView messageText;
        final TextView detailText;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            statusBadge = itemView.findViewById(R.id.logStatusBadge);
            timeText = itemView.findViewById(R.id.logTimeText);
            routeText = itemView.findViewById(R.id.logRouteText);
            messageText = itemView.findViewById(R.id.logMessageText);
            detailText = itemView.findViewById(R.id.logDetailText);
        }
    }
}
