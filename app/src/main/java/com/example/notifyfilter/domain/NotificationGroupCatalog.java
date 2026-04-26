package com.example.notifyfilter.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class NotificationGroupCatalog {

    public static final String IMPORTANT = "Important";
    public static final String SECURITY = "Security";
    public static final String FINANCE = "Finance";
    public static final String MESSAGE = "Message";
    public static final String SCHEDULE = "Schedule";
    public static final String DELIVERY = "Delivery";
    public static final String SOCIAL = "Social";
    public static final String SYSTEM = "System";
    public static final String PROMO = "Promo";
    public static final String GENERAL = "General";

    public static final List<String> ORDERED = Collections.unmodifiableList(Arrays.asList(
            IMPORTANT,
            SECURITY,
            FINANCE,
            MESSAGE,
            SCHEDULE,
            DELIVERY,
            SOCIAL,
            SYSTEM,
            PROMO,
            GENERAL
    ));

    public static final Set<String> DEFAULT_ALLOWED = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            IMPORTANT,
            SECURITY,
            FINANCE,
            MESSAGE,
            SCHEDULE,
            DELIVERY,
            SOCIAL,
            SYSTEM,
            GENERAL
    )));

    private NotificationGroupCatalog() {
    }
}
