package com.riverwatch.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "riverwatch")
public class AppProperties {
    private String jwtSecret;
    private int accessTokenMinutes = 30;
    private int refreshTokenDays = 7;
    private int maxFailedLogins = 5;
    private int lockMinutes = 15;
    private boolean cookieSecure = false;
    private String corsOrigin = "";
    private Admin admin = new Admin();
    private Telegram telegram = new Telegram();
    private Forecast forecast = new Forecast();

    public static class Admin {
        private String name = "System Administrator";
        private String email = "";
        private String password = "";
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class Telegram {
        private String botToken = "";
        private String apiBase = "https://api.telegram.org";
        public String getBotToken() { return botToken; }
        public void setBotToken(String v) { this.botToken = v; }
        public String getApiBase() { return apiBase; }
        public void setApiBase(String v) { this.apiBase = v; }
        public boolean enabled() { return botToken != null && !botToken.isBlank(); }
    }

    public static class Forecast {
        private String apiBase = "https://api.open-meteo.com";
        private boolean schedulerEnabled = true;
        public String getApiBase() { return apiBase; }
        public void setApiBase(String v) { this.apiBase = v; }
        public boolean isSchedulerEnabled() { return schedulerEnabled; }
        public void setSchedulerEnabled(boolean v) { this.schedulerEnabled = v; }
    }

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    public int getAccessTokenMinutes() { return accessTokenMinutes; }
    public void setAccessTokenMinutes(int v) { this.accessTokenMinutes = v; }
    public int getRefreshTokenDays() { return refreshTokenDays; }
    public void setRefreshTokenDays(int v) { this.refreshTokenDays = v; }
    public int getMaxFailedLogins() { return maxFailedLogins; }
    public void setMaxFailedLogins(int v) { this.maxFailedLogins = v; }
    public int getLockMinutes() { return lockMinutes; }
    public void setLockMinutes(int v) { this.lockMinutes = v; }
    public boolean isCookieSecure() { return cookieSecure; }
    public void setCookieSecure(boolean v) { this.cookieSecure = v; }
    public String getCorsOrigin() { return corsOrigin; }
    public void setCorsOrigin(String v) { this.corsOrigin = v; }
    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin admin) { this.admin = admin; }
    public Telegram getTelegram() { return telegram; }
    public void setTelegram(Telegram v) { this.telegram = v; }
    public Forecast getForecast() { return forecast; }
    public void setForecast(Forecast v) { this.forecast = v; }
}
