package com.riverwatch.threshold;

public enum Severity {
    ADVISORY(1), WARNING(2), CRITICAL(3);

    private final int rank;
    Severity(int rank) { this.rank = rank; }
    public int rank() { return rank; }
    public String label() { return name().charAt(0) + name().substring(1).toLowerCase(); }
}
