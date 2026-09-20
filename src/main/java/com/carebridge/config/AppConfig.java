package com.carebridge.config;

public class AppConfig {

    private static final String APPLICATION_NAME =
            "CareBridge";

    private static final String APPLICATION_VERSION =
            "1.0.0";

    private static final String DATE_FORMAT =
            "dd-MM-yyyy";

    private static final String TIME_FORMAT =
            "HH:mm";


    public static String getApplicationName() {

        return APPLICATION_NAME;
    }


    public static String getApplicationVersion() {

        return APPLICATION_VERSION;
    }


    public static String getDateFormat() {

        return DATE_FORMAT;
    }


    public static String getTimeFormat() {

        return TIME_FORMAT;
    }
}