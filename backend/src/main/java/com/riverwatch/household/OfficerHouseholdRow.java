package com.riverwatch.household;

public record OfficerHouseholdRow(Long householdId, String householdName, String residentName, String addressDescription,
                                  String zoneName, int memberCount, String contactNumber, boolean telegramLinked,
                                  boolean notifyEnabled, String verificationStatus) {}
