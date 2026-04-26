package com.example.notifyfilter.ui;

import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notifyfilter.R;
import com.example.notifyfilter.data.NotificationRecord;
import com.example.notifyfilter.domain.NotificationGroupCatalog;
import com.example.notifyfilter.domain.NotificationGroupCodec;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {

    public interface Listener {
        void onOpen(NotificationRecord record);
        void onDelete(NotificationRecord record);
    }

    private final List<NotificationRecord> items = new ArrayList<>();
    private final Listener listener;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final LruCache<String, Drawable> iconCache = new LruCache<>(64);
    private final Set<String> allowedGroups = new LinkedHashSet<>(NotificationGroupCatalog.DEFAULT_ALLOWED);
    private PackageManager packageManager;
    private LayoutInflater inflater;

    public NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<NotificationRecord> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public void setAllowedGroups(Set<String> groups) {
        allowedGroups.clear();
        if (groups != null) {
            allowedGroups.addAll(groups);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (packageManager == null) {
            packageManager = parent.getContext().getPackageManager();
        }
        if (inflater == null) {
            inflater = LayoutInflater.from(parent.getContext());
        }
        View v = inflater.inflate(R.layout.item_notification, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        NotificationRecord r = items.get(position);
        List<String> groups = decodeGroups(r.groupLabel, h.itemView.getContext().getString(R.string.notification_group_fallback));
        h.app.setText(r.appName);
        h.time.setText(timeFormat.format(new Date(r.postedAt)));
        h.title.setText(r.title.isEmpty()
                ? h.itemView.getContext().getString(R.string.notification_no_title)
                : r.title);
        h.text.setText(r.text.isEmpty()
                ? h.itemView.getContext().getString(R.string.notification_no_text)
                : r.text);
        bindGroupChips(h.groupChips, groups);
        h.meta.setText(r.packageName);

        if (isBlockedByCurrentSettings(r.groupLabel)) {
            h.statusIcon.setImageResource(R.drawable.ic_hero_bell_slash);
            h.statusIcon.setContentDescription(
                    h.itemView.getContext().getString(R.string.notification_icon_blocked_desc));
        } else {
            h.statusIcon.setImageResource(R.drawable.ic_hero_bell);
            h.statusIcon.setContentDescription(
                    h.itemView.getContext().getString(R.string.notification_icon_allowed_desc));
        }
        bindIcon(h, r.packageName, r.appName);

        h.itemView.setOnClickListener(v -> listener.onOpen(r));
        h.itemView.setOnLongClickListener(v -> {
            listener.onDelete(r);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Nullable
    public NotificationRecord getItemAt(int position) {
        if (position < 0 || position >= items.size()) {
            return null;
        }
        return items.get(position);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView iconFallback;
        final TextView app;
        final TextView time;
        final ImageView statusIcon;
        final ChipGroup groupChips;
        final TextView title;
        final TextView text;
        final TextView meta;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.itemIcon);
            iconFallback = itemView.findViewById(R.id.itemIconFallback);
            app = itemView.findViewById(R.id.itemApp);
            time = itemView.findViewById(R.id.itemTime);
            statusIcon = itemView.findViewById(R.id.itemStatusIcon);
            groupChips = itemView.findViewById(R.id.itemGroupChips);
            title = itemView.findViewById(R.id.itemTitle);
            text = itemView.findViewById(R.id.itemText);
            meta = itemView.findViewById(R.id.itemMeta);
        }
    }

    private void bindIcon(@NonNull Holder holder, @NonNull String packageName, @NonNull String appName) {
        Drawable cached = iconCache.get(packageName);
        if (cached != null) {
            holder.icon.setImageDrawable(cached);
            holder.icon.setVisibility(View.VISIBLE);
            holder.iconFallback.setVisibility(View.GONE);
            return;
        }
        if (packageManager != null) {
            try {
                Drawable icon = packageManager.getApplicationIcon(packageName);
                iconCache.put(packageName, icon);
                holder.icon.setImageDrawable(icon);
                holder.icon.setVisibility(View.VISIBLE);
                holder.iconFallback.setVisibility(View.GONE);
                return;
            } catch (PackageManager.NameNotFoundException ignored) {
                // Fall through to text fallback.
            }
        }
        holder.icon.setVisibility(View.GONE);
        holder.iconFallback.setText(appName.isEmpty() ? "?" : appName.substring(0, 1).toUpperCase(Locale.getDefault()));
        holder.iconFallback.setVisibility(View.VISIBLE);
    }

    private List<String> decodeGroups(String encoded, String fallback) {
        List<String> groups = NotificationGroupCodec.decode(encoded);
        if (groups.isEmpty()) {
            return List.of(fallback);
        }
        return groups;
    }

    private void bindGroupChips(@NonNull ChipGroup chipGroup, @NonNull List<String> groups) {
        chipGroup.removeAllViews();
        if (inflater == null) {
            inflater = LayoutInflater.from(chipGroup.getContext());
        }
        for (String group : groups) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_notification_group_chip, chipGroup, false);
            chip.setText(GroupLabelFormatter.toDisplay(chipGroup.getContext(), group));
            chipGroup.addView(chip);
        }
    }

    private boolean isBlockedByCurrentSettings(String encodedGroups) {
        for (String group : NotificationGroupCodec.decode(encodedGroups)) {
            if (allowedGroups.contains(group)) {
                return false;
            }
        }
        return true;
    }
}
