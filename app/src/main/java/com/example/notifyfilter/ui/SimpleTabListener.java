package com.example.notifyfilter.ui;

import com.google.android.material.tabs.TabLayout;

public class SimpleTabListener implements TabLayout.OnTabSelectedListener {

    private final Runnable onChanged;

    public SimpleTabListener(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    public void onTabSelected(TabLayout.Tab tab) {
        onChanged.run();
    }

    @Override
    public void onTabUnselected(TabLayout.Tab tab) {
    }

    @Override
    public void onTabReselected(TabLayout.Tab tab) {
        onChanged.run();
    }
}
