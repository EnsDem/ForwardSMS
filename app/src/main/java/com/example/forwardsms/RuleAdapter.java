package com.example.forwardsms;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

public class RuleAdapter extends RecyclerView.Adapter<RuleAdapter.RuleViewHolder> {

    public interface RuleActionListener {
        void onRuleToggle(ForwardRule rule, boolean enabled);

        void onRuleEdit(ForwardRule rule);

        void onRuleDelete(ForwardRule rule);
    }

    private final List<ForwardRule> rules = new ArrayList<>();
    private final RuleActionListener listener;

    public RuleAdapter(RuleActionListener listener) {
        this.listener = listener;
    }

    public void setRules(List<ForwardRule> newRules) {
        rules.clear();
        if (newRules != null) {
            rules.addAll(newRules);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RuleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_rule, parent, false);
        return new RuleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RuleViewHolder holder, int position) {
        ForwardRule rule = rules.get(position);
        android.content.Context ctx = holder.itemView.getContext();

        if (rule.getLabel() != null && !rule.getLabel().isEmpty()) {
            holder.labelText.setVisibility(View.VISIBLE);
            holder.labelText.setText(rule.getLabel());
        } else {
            holder.labelText.setVisibility(View.GONE);
        }

        String displayFrom = rule.isWildcard()
                ? ctx.getString(R.string.rule_sender_wildcard)
                : rule.getReceiveNo();
        holder.fromText.setText(ctx.getString(R.string.rule_from_format, displayFrom));
        holder.toText.setText(ctx.getString(R.string.rule_to_format, rule.getForwardNo()));

        if (rule.getKeyword() != null && !rule.getKeyword().isEmpty()) {
            holder.keywordText.setText(ctx.getString(R.string.rule_keyword_format, rule.getKeyword()));
        } else {
            holder.keywordText.setText(ctx.getString(R.string.rule_keyword_all));
        }

        holder.senderModeText.setText(rule.isIncludeSender()
                ? R.string.rule_include_sender_badge
                : R.string.rule_raw_message_badge);

        holder.itemView.setAlpha(rule.isEnabled() ? 1.0f : 0.6f);

        // Clear previous listener before updating checked state to prevent recycling loops
        holder.enabledSwitch.setOnCheckedChangeListener(null);
        holder.enabledSwitch.setChecked(rule.isEnabled());
        holder.enabledSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            rule.setEnabled(isChecked);
            holder.itemView.setAlpha(isChecked ? 1.0f : 0.6f);
            if (listener != null) {
                listener.onRuleToggle(rule, isChecked);
            }
        });

        holder.editBtn.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRuleEdit(rule);
            }
        });

        holder.deleteBtn.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRuleDelete(rule);
            }
        });
    }

    @Override
    public int getItemCount() {
        return rules.size();
    }

    static final class RuleViewHolder extends RecyclerView.ViewHolder {
        final TextView labelText;
        final TextView fromText;
        final TextView toText;
        final TextView keywordText;
        final TextView senderModeText;
        final MaterialSwitch enabledSwitch;
        final ImageButton editBtn;
        final ImageButton deleteBtn;

        RuleViewHolder(@NonNull View itemView) {
            super(itemView);
            labelText = itemView.findViewById(R.id.ruleLabelText);
            fromText = itemView.findViewById(R.id.ruleFromText);
            toText = itemView.findViewById(R.id.ruleToText);
            keywordText = itemView.findViewById(R.id.ruleKeywordText);
            senderModeText = itemView.findViewById(R.id.ruleSenderModeText);
            enabledSwitch = itemView.findViewById(R.id.ruleEnabledSwitch);
            editBtn = itemView.findViewById(R.id.editRuleBtn);
            deleteBtn = itemView.findViewById(R.id.deleteRuleBtn);
        }
    }
}
