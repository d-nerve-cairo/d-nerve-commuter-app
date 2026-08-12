package com.dnervecairo.commuter.utils;

/**
 * Application-wide constants.
 */
public final class Constants {

    private Constants() {
    }

    // ============ API Configuration ============

    public static final String BASE_URL = "http://172.25.19.54:8000/api/v1/";

    // public static final String BASE_URL = "http://10.0.2.2:8000/api/v1/";


    // API Timeouts (seconds)
    public static final int CONNECT_TIMEOUT = 30;
    public static final int READ_TIMEOUT = 30;
    public static final int WRITE_TIMEOUT = 30;

    // ============ API Endpoints ============

    public static final String ENDPOINT_REGISTER = "commuters/register";
    public static final String ENDPOINT_LOGIN = "commuters/login";
    public static final String ENDPOINT_REFRESH_TOKEN = "commuters/refresh";
    public static final String ENDPOINT_PROFILE = "commuters/me";

    public static final String ENDPOINT_NEARBY_ROUTES = "commuter/nearby-routes";
    public static final String ENDPOINT_SEARCH_ROUTES = "routes/search";
    public static final String ENDPOINT_ROUTE_DETAILS = "routes/{route_id}";
    public static final String ENDPOINT_ROUTE_ETA = "commuter/route-eta";

    public static final String ENDPOINT_FAVORITES = "commuters/favorites";
    public static final String ENDPOINT_ADD_FAVORITE = "commuters/favorites";
    public static final String ENDPOINT_REMOVE_FAVORITE = "commuters/favorites/{route_id}";

    public static final String ENDPOINT_TRIP_HISTORY = "commuters/trips";
    public static final String ENDPOINT_START_TRIP = "commuters/trips/start";
    public static final String ENDPOINT_END_TRIP = "commuters/trips/{trip_id}/end";

    // ============ Request/Response Keys ============

    public static final String KEY_EMAIL = "email";
    public static final String KEY_PASSWORD = "password";
    public static final String KEY_FIRST_NAME = "first_name";
    public static final String KEY_LAST_NAME = "last_name";
    public static final String KEY_PHONE = "phone";
    public static final String KEY_TOKEN = "access_token";
    public static final String KEY_REFRESH_TOKEN = "refresh_token";
    public static final String KEY_TOKEN_TYPE = "token_type";

    // ============ Location Settings ============

    public static final double DEFAULT_LATITUDE = 30.0444;
    public static final double DEFAULT_LONGITUDE = 31.2357;

    public static final long LOCATION_UPDATE_INTERVAL = 10000;
    public static final long LOCATION_FASTEST_INTERVAL = 5000;

    public static final double DEFAULT_SEARCH_RADIUS_KM = 2.0;
    public static final double MAX_SEARCH_RADIUS_KM = 10.0;

    // ============ Map Settings ============

    public static final float DEFAULT_ZOOM = 14f;
    public static final float MIN_ZOOM = 10f;
    public static final float MAX_ZOOM = 18f;
    public static final int MAP_PADDING = 100;

    // ============ Live Tracking — Polling & Staleness ============

    /** Polling interval for search results — check for active drivers */
    public static final long COMMUTER_SEARCH_POLL_INTERVAL = 30000; // 30 seconds

    /** Polling interval for route details — update driver marker */
    public static final long COMMUTER_DETAILS_POLL_INTERVAL = 15000; // 15 seconds

    /**
     * If driver's last_updated is older than this, show "Location may be outdated"
     */
    public static final long LOCATION_STALE_WARNING = 120000; // 2 minutes

    /** If driver's last_updated is older than this, hide the marker entirely */
    public static final long LOCATION_STALE_HIDE = 300000; // 5 minutes

    // ============ UI Constants ============

    public static final int BOTTOM_SHEET_PEEK_HEIGHT = 200;

    public static final long ANIM_DURATION_SHORT = 200;
    public static final long ANIM_DURATION_MEDIUM = 300;
    public static final long ANIM_DURATION_LONG = 500;
    public static final long SPLASH_DURATION = 2000;
    public static final long ITEM_ANIMATION_DELAY = 50;

    // ============ Validation Constants ============

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 128;
    public static final int MIN_NAME_LENGTH = 2;
    public static final int MAX_NAME_LENGTH = 50;
    public static final String EMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    public static final String PHONE_PATTERN = "^\\+?[0-9]{10,15}$";

    // ============ Cache Settings ============

    public static final int ROUTES_CACHE_EXPIRY = 30;
    public static final int ETA_CACHE_EXPIRY = 1;
    public static final int MAX_RECENT_SEARCHES = 10;
    public static final int MAX_CACHED_ROUTES = 50;

    // ============ Intent Extras ============

    public static final String EXTRA_ROUTE = "extra_route";
    public static final String EXTRA_ROUTE_ID = "extra_route_id";
    public static final String EXTRA_ORIGIN = "extra_origin";
    public static final String EXTRA_DESTINATION = "extra_destination";
    public static final String EXTRA_LATITUDE = "extra_latitude";
    public static final String EXTRA_LONGITUDE = "extra_longitude";

    // ============ Request Codes ============

    public static final int REQUEST_LOCATION_PERMISSION = 1001;
    public static final int REQUEST_NOTIFICATION_PERMISSION = 1002;
    public static final int REQUEST_SETTINGS = 1003;

    // ============ Notification Channels ============

    public static final String CHANNEL_ID_ETA = "dnerve_commuter_eta";
    public static final String CHANNEL_ID_TRIP = "dnerve_commuter_trip";
    public static final String CHANNEL_ID_GENERAL = "dnerve_commuter_general";
}
