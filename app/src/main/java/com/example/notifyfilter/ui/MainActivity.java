package com.example.notifyfilter.ui;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.LruCache;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notifyfilter.R;
import com.example.notifyfilter.data.NotificationRecord;
import com.example.notifyfilter.domain.NotificationGroupCatalog;
import com.example.notifyfilter.domain.NotificationGroupCodec;
import com.example.notifyfilter.domain.NotificationListFilter;
import com.example.notifyfilter.domain.PersonalizationSettings;
import com.example.notifyfilter.receiver.NotificationActionReceiver;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final String TAB_ID_ALL = "all_apps";
    private static final String TAB_ID_OTHER = "other_apps";

    private MainViewModel viewModel;
    private NotificationAdapter adapter;
    private TextView emptyText;
    private TabLayout appTabLayout;
    private TabLayout typeTabLayout;
    private PersonalizationSettings personalizationSettings;

    private List<NotificationRecord> latest = new ArrayList<>();
    private final List<AppTabSpec> appTabs = new ArrayList<>();
    private Set<String> otherAppPackages = new LinkedHashSet<>();
    private PackageManager packageManager;
    private final LruCache<String, Drawable> appIconCache = new LruCache<>(64);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        appTabLayout = findViewById(R.id.appTabLayout);
        typeTabLayout = findViewById(R.id.typeTabLayout);
        emptyText = findViewById(R.id.emptyText);

        Button personalizeButton = findViewById(R.id.personalizeButton);
        Button otherAppsButton = findViewById(R.id.otherAppsButton);
        Button deleteFilteredButton = findViewById(R.id.deleteFilteredButton);

        personalizationSettings = new PersonalizationSettings(this);
        packageManager = getPackageManager();
        otherAppPackages = personalizationSettings.getOtherAppPackages();

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NotificationAdapter(new NotificationAdapter.Listener() {
            @Override
            public void onOpen(NotificationRecord record) {
                Intent intent = new Intent(MainActivity.this, NotificationActionReceiver.class);
                intent.setAction(NotificationActionReceiver.ACTION_OPEN);
                intent.putExtra(NotificationActionReceiver.EXTRA_KEY, record.notificationKey);
                intent.putExtra(NotificationActionReceiver.EXTRA_ROW_ID, record.id);
                intent.putExtra(NotificationActionReceiver.EXTRA_PACKAGE_NAME, record.packageName);
                intent.putExtra(NotificationActionReceiver.EXTRA_TITLE, record.title);
                intent.putExtra(NotificationActionReceiver.EXTRA_TEXT, record.text);
                sendBroadcast(intent);
            }

            @Override
            public void onDelete(NotificationRecord record) {
                viewModel.deleteById(record.id);
            }
        });
        adapter.setAllowedGroups(personalizationSettings.getAllowedGroups());
        recyclerView.setAdapter(adapter);
        attachSwipeToDelete(recyclerView);

        personalizeButton.setOnClickListener(v -> showPersonalizationDialog());
        otherAppsButton.setOnClickListener(v -> showOtherAppsDialog());
        deleteFilteredButton.setOnClickListener(v -> confirmDeleteCurrentFilteredNotifications());

        setupTabs();

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        viewModel.getNotifications().observe(this, records -> {
            latest = records == null ? new ArrayList<>() : records;
            rebuildAppTabs(latest);
            rebuildTypeTabs(latest);
            render();
        });
    }

    private void attachSwipeToDelete(RecyclerView recyclerView) {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(
                    @NonNull RecyclerView recyclerView,
                    @NonNull RecyclerView.ViewHolder viewHolder,
                    @NonNull RecyclerView.ViewHolder target
            ) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                NotificationRecord swiped = adapter.getItemAt(position);
                if (swiped == null) {
                    adapter.notifyItemChanged(position);
                    return;
                }
                viewModel.deleteById(swiped.id);
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(recyclerView);
    }

    private void setupTabs() {
        appTabLayout.addOnTabSelectedListener(new SimpleTabListener(this::render));
        typeTabLayout.addOnTabSelectedListener(new SimpleTabListener(this::render));
        rebuildAppTabs(latest);
        rebuildTypeTabs(latest);
    }

    private void rebuildAppTabs(List<NotificationRecord> list) {
        String selectedId = selectedAppTabId();
        Map<String, String> knownApps = collectKnownApps(list);

        appTabs.clear();
        appTabs.add(AppTabSpec.all(allAppsLabel()));

        for (Map.Entry<String, String> entry : knownApps.entrySet()) {
            String packageName = entry.getKey();
            String appName = entry.getValue();
            if (otherAppPackages.contains(packageName)) {
                continue;
            }
            appTabs.add(AppTabSpec.app(packageName, appName));
        }

        boolean hasOtherApps = false;
        for (String packageName : otherAppPackages) {
            if (knownApps.containsKey(packageName)) {
                hasOtherApps = true;
                break;
            }
        }
        if (hasOtherApps) {
            appTabs.add(AppTabSpec.other(otherAppsLabel()));
        }

        appTabLayout.removeAllTabs();
        TabLayout.Tab toSelect = null;
        for (AppTabSpec spec : appTabs) {
            TabLayout.Tab tab = appTabLayout.newTab();
            tab.setTag(spec.id);
            tab.setCustomView(createAppTabView(spec));
            appTabLayout.addTab(tab);
            if (spec.id.equals(selectedId)) {
                toSelect = tab;
            }
        }
        if (toSelect != null) {
            toSelect.select();
        }
    }

    private View createAppTabView(AppTabSpec spec) {
        View view = getLayoutInflater().inflate(R.layout.item_app_tab, appTabLayout, false);
        ImageView iconView = view.findViewById(R.id.tabIcon);
        TextView textView = view.findViewById(R.id.tabText);
        textView.setText(spec.label);

        if (TAB_ID_ALL.equals(spec.id)) {
            iconView.setImageResource(R.drawable.ic_hero_bell);
            return view;
        }
        if (TAB_ID_OTHER.equals(spec.id)) {
            iconView.setImageResource(android.R.drawable.ic_menu_more);
            return view;
        }

        Drawable cached = appIconCache.get(spec.packageName);
        if (cached != null) {
            iconView.setImageDrawable(cached);
            return view;
        }
        try {
            Drawable icon = packageManager.getApplicationIcon(spec.packageName);
            appIconCache.put(spec.packageName, icon);
            iconView.setImageDrawable(icon);
        } catch (PackageManager.NameNotFoundException e) {
            iconView.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        return view;
    }

    private void rebuildTypeTabs(List<NotificationRecord> list) {
        String selectedGroupKey = selectedGroupLabel();
        Set<String> groups = new LinkedHashSet<>();
        groups.add(allTypesLabel());
        groups.addAll(personalizationSettings.getGroupOrder());
        for (NotificationRecord r : list) {
            for (String group : NotificationGroupCodec.decode(r.groupLabel)) {
                groups.add(group);
            }
        }
        rebuildTextTabs(typeTabLayout, groups, selectedGroupKey);
    }

    private void render() {
        List<NotificationRecord> filtered = displayedNotifications();
        adapter.setAllowedGroups(personalizationSettings.getAllowedGroups());
        adapter.submit(filtered);
        if (filtered.isEmpty()) {
            emptyText.setText(R.string.empty_text);
        } else {
            emptyText.setText("");
        }
    }

    private List<NotificationRecord> displayedNotifications() {
        AppTabSpec selectedApp = selectedAppTabSpec();
        String groupLabel = selectedGroupLabel();

        List<NotificationRecord> appFiltered = new ArrayList<>();
        for (NotificationRecord record : latest) {
            if (matchesSelectedApp(record, selectedApp)) {
                appFiltered.add(record);
            }
        }
        return NotificationListFilter.filterByGroup(appFiltered, groupLabel, allTypesLabel());
    }

    private boolean matchesSelectedApp(NotificationRecord record, AppTabSpec selectedApp) {
        if (selectedApp == null || TAB_ID_ALL.equals(selectedApp.id)) {
            return !otherAppPackages.contains(record.packageName);
        }
        if (TAB_ID_OTHER.equals(selectedApp.id)) {
            return otherAppPackages.contains(record.packageName);
        }
        if (selectedApp.packageName == null) {
            return false;
        }
        return selectedApp.packageName.equals(record.packageName) && !otherAppPackages.contains(record.packageName);
    }

    private void confirmDeleteCurrentFilteredNotifications() {
        AppTabSpec selectedApp = selectedAppTabSpec();
        String groupLabel = selectedGroupLabel();

        List<NotificationRecord> appFiltered = new ArrayList<>();
        for (NotificationRecord record : latest) {
            if (matchesSelectedAppForBulkDelete(record, selectedApp)) {
                appFiltered.add(record);
            }
        }
        List<NotificationRecord> filtered = NotificationListFilter.filterByGroup(appFiltered, groupLabel, allTypesLabel());
        if (filtered.isEmpty()) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(getString(R.string.delete_filtered_confirm_message, filtered.size()))
                .setPositiveButton(R.string.delete_confirm_positive, (dialog, which) -> deleteNotifications(filtered))
                .setNegativeButton(R.string.delete_confirm_negative, null)
                .show();
    }

    private void deleteNotifications(List<NotificationRecord> filtered) {
        List<Long> ids = new ArrayList<>(filtered.size());
        for (NotificationRecord record : filtered) {
            ids.add(record.id);
        }
        viewModel.deleteByIds(ids);
    }

    private boolean matchesSelectedAppForBulkDelete(NotificationRecord record, AppTabSpec selectedApp) {
        if (selectedApp == null || TAB_ID_ALL.equals(selectedApp.id)) {
            return true;
        }
        if (TAB_ID_OTHER.equals(selectedApp.id)) {
            return otherAppPackages.contains(record.packageName);
        }
        if (selectedApp.packageName == null) {
            return false;
        }
        return selectedApp.packageName.equals(record.packageName);
    }

    private String selectedGroupLabel() {
        TabLayout.Tab typeTab = typeTabLayout.getTabAt(typeTabLayout.getSelectedTabPosition());
        if (typeTab == null || !(typeTab.getTag() instanceof String)) {
            return allTypesLabel();
        }
        return (String) typeTab.getTag();
    }

    private String selectedAppTabId() {
        TabLayout.Tab selected = appTabLayout.getTabAt(appTabLayout.getSelectedTabPosition());
        if (selected == null || !(selected.getTag() instanceof String)) {
            return TAB_ID_ALL;
        }
        return (String) selected.getTag();
    }

    private AppTabSpec selectedAppTabSpec() {
        String selectedId = selectedAppTabId();
        for (AppTabSpec spec : appTabs) {
            if (spec.id.equals(selectedId)) {
                return spec;
            }
        }
        return AppTabSpec.all(allAppsLabel());
    }

    private String selectedTabText(TabLayout tabLayout, String fallback) {
        TabLayout.Tab selected = tabLayout.getTabAt(tabLayout.getSelectedTabPosition());
        if (selected == null || !(selected.getTag() instanceof String)) {
            return fallback;
        }
        return (String) selected.getTag();
    }

    private void rebuildTextTabs(TabLayout tabLayout, Set<String> names, String selectedText) {
        tabLayout.removeAllTabs();
        TabLayout.Tab toSelect = null;
        for (String name : names) {
            TabLayout.Tab tab = tabLayout.newTab();
            tab.setTag(name);
            tab.setText(GroupLabelFormatter.toDisplay(this, name));
            tabLayout.addTab(tab);
            if (name.equals(selectedText)) {
                toSelect = tab;
            }
        }
        if (toSelect != null) {
            toSelect.select();
        }
    }

    private void showPersonalizationDialog() {
        List<String> groups = personalizationSettings.getGroupOrder();
        Set<String> currentAllowed = personalizationSettings.getAllowedGroups();

        List<ChecklistItem> items = new ArrayList<>();
        for (String group : groups) {
            items.add(ChecklistItem.withoutIcon(
                    group,
                    GroupLabelFormatter.toDisplay(this, group),
                    groupDescription(group)
            ));
        }

        showReorderableChecklistDialog(
                getString(R.string.personalization_dialog_title),
                getString(R.string.personalization_dialog_description),
                items,
                currentAllowed,
                (dialog, which) -> {
                    Set<String> allowed = new LinkedHashSet<>();
                    List<String> order = new ArrayList<>(items.size());
                    for (ChecklistItem item : items) {
                        order.add(item.key);
                        if (item.checked) {
                            allowed.add(item.key);
                        }
                    }
                    personalizationSettings.setAllowedGroups(allowed);
                    personalizationSettings.setGroupOrder(order);
                    rebuildTypeTabs(latest);
                    render();
                }
        );
    }

    private void showOtherAppsDialog() {
        Map<String, String> selectableApps = collectSelectableAppsForOtherTab();
        if (selectableApps.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.other_apps_dialog_title)
                    .setMessage(R.string.other_apps_dialog_empty)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }

        List<Map.Entry<String, String>> entries = new ArrayList<>(selectableApps.entrySet());
        entries.sort((a, b) -> a.getValue().compareToIgnoreCase(b.getValue()));

        List<ChecklistItem> items = new ArrayList<>();
        for (Map.Entry<String, String> entry : entries) {
            String packageName = entry.getKey();
            String appName = entry.getValue();
            Drawable icon = appIconCache.get(packageName);
            if (icon == null) {
                try {
                    icon = packageManager.getApplicationIcon(packageName);
                    appIconCache.put(packageName, icon);
                } catch (PackageManager.NameNotFoundException ignored) {
                    icon = packageManager.getDefaultActivityIcon();
                }
            }
            items.add(ChecklistItem.withIcon(packageName, appName, packageName, icon));
        }

        showChecklistDialog(
                getString(R.string.other_apps_dialog_title),
                getString(R.string.other_apps_dialog_description),
                items,
                otherAppPackages,
                (dialog, which) -> {
                    Set<String> selected = new LinkedHashSet<>();
                    for (ChecklistItem item : items) {
                        if (item.checked) {
                            selected.add(item.key);
                        }
                    }
                    personalizationSettings.setOtherAppPackages(selected);
                    otherAppPackages = selected;
                    rebuildAppTabs(latest);
                    render();
                }
        );
    }

    private Map<String, String> collectSelectableAppsForOtherTab() {
        Map<String, String> apps = new LinkedHashMap<>(personalizationSettings.getNotifiedApps());

        // Keep historical packages that may no longer be installed visible in settings.
        for (Map.Entry<String, String> entry : collectKnownApps(latest).entrySet()) {
            apps.putIfAbsent(entry.getKey(), entry.getValue());
        }

        return apps;
    }

    private void showChecklistDialog(
            String title,
            String description,
            List<ChecklistItem> items,
            Set<String> initiallyChecked,
            DialogInterface.OnClickListener onSaveClicked
    ) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_settings_checklist, null, false);
        TextView descriptionView = dialogView.findViewById(R.id.dialogDescription);
        LinearLayout container = dialogView.findViewById(R.id.dialogChecklistContainer);
        TextView summaryView = dialogView.findViewById(R.id.dialogSelectionSummary);

        descriptionView.setText(description);
        for (ChecklistItem item : items) {
            item.checked = initiallyChecked != null && initiallyChecked.contains(item.key);
            View row = getLayoutInflater().inflate(R.layout.item_settings_check, container, false);
            bindChecklistRow(row, item, summaryView, items);
            container.addView(row);
        }
        updateSelectionSummary(summaryView, items);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(R.string.personalization_dialog_save, onSaveClicked)
                .setNegativeButton(R.string.personalization_dialog_cancel, null)
                .show();
    }

    private void showReorderableChecklistDialog(
            String title,
            String description,
            List<ChecklistItem> items,
            Set<String> initiallyChecked,
            DialogInterface.OnClickListener onSaveClicked
    ) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_settings_checklist, null, false);
        TextView descriptionView = dialogView.findViewById(R.id.dialogDescription);
        LinearLayout container = dialogView.findViewById(R.id.dialogChecklistContainer);
        TextView summaryView = dialogView.findViewById(R.id.dialogSelectionSummary);

        descriptionView.setText(description);
        for (ChecklistItem item : items) {
            item.checked = initiallyChecked != null && initiallyChecked.contains(item.key);
        }
        renderReorderableChecklistRows(container, summaryView, items);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(R.string.personalization_dialog_save, onSaveClicked)
                .setNegativeButton(R.string.personalization_dialog_cancel, null)
                .show();
    }

    private void bindChecklistRow(
            View row,
            ChecklistItem item,
            TextView summaryView,
            List<ChecklistItem> items
    ) {
        ImageView iconView = row.findViewById(R.id.rowIcon);
        TextView titleView = row.findViewById(R.id.rowTitle);
        TextView subtitleView = row.findViewById(R.id.rowSubtitle);
        CheckBox checkBox = row.findViewById(R.id.rowCheck);
        ImageButton moveUpButton = row.findViewById(R.id.rowMoveUp);
        ImageButton moveDownButton = row.findViewById(R.id.rowMoveDown);

        titleView.setText(item.title);
        if (item.subtitle == null || item.subtitle.isEmpty()) {
            subtitleView.setVisibility(View.GONE);
        } else {
            subtitleView.setVisibility(View.VISIBLE);
            subtitleView.setText(item.subtitle);
        }

        if (item.icon == null) {
            iconView.setVisibility(View.GONE);
        } else {
            iconView.setVisibility(View.VISIBLE);
            iconView.setImageDrawable(item.icon);
        }

        moveUpButton.setVisibility(View.GONE);
        moveDownButton.setVisibility(View.GONE);
        checkBox.setChecked(item.checked);
        row.setOnClickListener(v -> {
            item.checked = !item.checked;
            checkBox.setChecked(item.checked);
            updateSelectionSummary(summaryView, items);
        });
    }

    private void renderReorderableChecklistRows(
            LinearLayout container,
            TextView summaryView,
            List<ChecklistItem> items
    ) {
        container.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            View row = getLayoutInflater().inflate(R.layout.item_settings_check, container, false);
            bindReorderableChecklistRow(row, items.get(i), i, container, summaryView, items);
            container.addView(row);
        }
        updateSelectionSummary(summaryView, items);
    }

    private void bindReorderableChecklistRow(
            View row,
            ChecklistItem item,
            int position,
            LinearLayout container,
            TextView summaryView,
            List<ChecklistItem> items
    ) {
        ImageView iconView = row.findViewById(R.id.rowIcon);
        TextView titleView = row.findViewById(R.id.rowTitle);
        TextView subtitleView = row.findViewById(R.id.rowSubtitle);
        CheckBox checkBox = row.findViewById(R.id.rowCheck);
        ImageButton moveUpButton = row.findViewById(R.id.rowMoveUp);
        ImageButton moveDownButton = row.findViewById(R.id.rowMoveDown);

        titleView.setText(item.title);
        if (item.subtitle == null || item.subtitle.isEmpty()) {
            subtitleView.setVisibility(View.GONE);
        } else {
            subtitleView.setVisibility(View.VISIBLE);
            subtitleView.setText(item.subtitle);
        }

        if (item.icon == null) {
            iconView.setVisibility(View.GONE);
        } else {
            iconView.setVisibility(View.VISIBLE);
            iconView.setImageDrawable(item.icon);
        }

        checkBox.setChecked(item.checked);
        row.setOnClickListener(v -> {
            item.checked = !item.checked;
            checkBox.setChecked(item.checked);
            updateSelectionSummary(summaryView, items);
        });

        moveUpButton.setVisibility(View.VISIBLE);
        moveDownButton.setVisibility(View.VISIBLE);

        boolean canMoveUp = position > 0;
        boolean canMoveDown = position < items.size() - 1;
        moveUpButton.setEnabled(canMoveUp);
        moveDownButton.setEnabled(canMoveDown);
        moveUpButton.setAlpha(canMoveUp ? 1f : 0.35f);
        moveDownButton.setAlpha(canMoveDown ? 1f : 0.35f);

        moveUpButton.setOnClickListener(v -> {
            if (!canMoveUp) {
                return;
            }
            ChecklistItem current = items.get(position);
            items.set(position, items.get(position - 1));
            items.set(position - 1, current);
            renderReorderableChecklistRows(container, summaryView, items);
        });
        moveDownButton.setOnClickListener(v -> {
            if (!canMoveDown) {
                return;
            }
            ChecklistItem current = items.get(position);
            items.set(position, items.get(position + 1));
            items.set(position + 1, current);
            renderReorderableChecklistRows(container, summaryView, items);
        });
    }

    private void updateSelectionSummary(TextView summaryView, List<ChecklistItem> items) {
        int selectedCount = 0;
        for (ChecklistItem item : items) {
            if (item.checked) {
                selectedCount++;
            }
        }
        summaryView.setText(getString(R.string.settings_dialog_selection_summary, selectedCount, items.size()));
    }

    private Map<String, String> collectKnownApps(List<NotificationRecord> list) {
        Map<String, String> apps = new LinkedHashMap<>();
        for (NotificationRecord record : list) {
            if (!apps.containsKey(record.packageName)) {
                apps.put(record.packageName, record.appName);
            }
        }
        return apps;
    }

    private String allAppsLabel() {
        return getString(R.string.tab_all_apps);
    }

    private String allTypesLabel() {
        return getString(R.string.tab_all_types);
    }

    private String otherAppsLabel() {
        return getString(R.string.tab_other_apps);
    }

    private String groupDescription(String group) {
        if (NotificationGroupCatalog.IMPORTANT.equals(group)) {
            return getString(R.string.group_description_important);
        }
        if (NotificationGroupCatalog.SECURITY.equals(group)) {
            return getString(R.string.group_description_security);
        }
        if (NotificationGroupCatalog.FINANCE.equals(group)) {
            return getString(R.string.group_description_finance);
        }
        if (NotificationGroupCatalog.MESSAGE.equals(group)) {
            return getString(R.string.group_description_message);
        }
        if (NotificationGroupCatalog.SCHEDULE.equals(group)) {
            return getString(R.string.group_description_schedule);
        }
        if (NotificationGroupCatalog.DELIVERY.equals(group)) {
            return getString(R.string.group_description_delivery);
        }
        if (NotificationGroupCatalog.SOCIAL.equals(group)) {
            return getString(R.string.group_description_social);
        }
        if (NotificationGroupCatalog.SYSTEM.equals(group)) {
            return getString(R.string.group_description_system);
        }
        if (NotificationGroupCatalog.PROMO.equals(group)) {
            return getString(R.string.group_description_promo);
        }
        return getString(R.string.group_description_general);
    }

    private static final class AppTabSpec {
        final String id;
        final String label;
        @Nullable
        final String packageName;

        private AppTabSpec(String id, String label, @Nullable String packageName) {
            this.id = id;
            this.label = label;
            this.packageName = packageName;
        }

        static AppTabSpec all(String label) {
            return new AppTabSpec(TAB_ID_ALL, label, null);
        }

        static AppTabSpec other(String label) {
            return new AppTabSpec(TAB_ID_OTHER, label, null);
        }

        static AppTabSpec app(String packageName, String label) {
            return new AppTabSpec("app:" + packageName, label, packageName);
        }
    }

    private static final class ChecklistItem {
        final String key;
        final String title;
        @Nullable
        final String subtitle;
        @Nullable
        final Drawable icon;
        boolean checked;

        private ChecklistItem(String key, String title, @Nullable String subtitle, @Nullable Drawable icon) {
            this.key = key;
            this.title = title;
            this.subtitle = subtitle;
            this.icon = icon;
        }

        static ChecklistItem withoutIcon(String key, String title, @Nullable String subtitle) {
            return new ChecklistItem(key, title, subtitle, null);
        }

        static ChecklistItem withIcon(String key, String title, @Nullable String subtitle, @Nullable Drawable icon) {
            return new ChecklistItem(key, title, subtitle, icon);
        }
    }
}
