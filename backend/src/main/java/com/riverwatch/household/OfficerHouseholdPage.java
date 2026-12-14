package com.riverwatch.household;

import java.util.List;

public record OfficerHouseholdPage(List<OfficerHouseholdRow> items, int page, int size, long total,
                                   long telegramRecipients) {}
