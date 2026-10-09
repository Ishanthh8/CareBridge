package com.carebridge.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class TwilioNotificationService {

    private final String accountSid;
    private final String authToken;
    private final String smsFrom;
    private final String whatsappFrom;

    private final HttpClient httpClient;

    public TwilioNotificationService() {

        accountSid =
                System.getenv(
                        "TWILIO_ACCOUNT_SID"
                );

        authToken =
                System.getenv(
                        "TWILIO_AUTH_TOKEN"
                );

        smsFrom =
                System.getenv(
                        "TWILIO_SMS_FROM"
                );

        whatsappFrom =
                System.getenv(
                        "TWILIO_WHATSAPP_FROM"
                );

        httpClient =
                HttpClient.newHttpClient();
    }

    public boolean isConfigured() {

        return accountSid != null
                && !accountSid.isBlank()
                && authToken != null
                && !authToken.isBlank();
    }

    public void sendSms(
            String phoneNumber,
            String message
    ) throws IOException, InterruptedException {

        if (!isConfigured()) {

            throw new IllegalStateException(
                    "Twilio is not configured. "
                            + "Set TWILIO_ACCOUNT_SID and "
                            + "TWILIO_AUTH_TOKEN."
            );
        }

        if (
                smsFrom == null
                        || smsFrom.isBlank()
        ) {

            throw new IllegalStateException(
                    "TWILIO_SMS_FROM is not configured."
            );
        }

        if (
                phoneNumber == null
                        || phoneNumber.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "Phone number cannot be empty."
            );
        }

        sendMessage(
                smsFrom,
                phoneNumber,
                message
        );
    }

    public void sendWhatsApp(
            String phoneNumber,
            String message
    ) throws IOException, InterruptedException {

        if (!isConfigured()) {

            throw new IllegalStateException(
                    "Twilio is not configured. "
                            + "Set TWILIO_ACCOUNT_SID and "
                            + "TWILIO_AUTH_TOKEN."
            );
        }

        if (
                whatsappFrom == null
                        || whatsappFrom.isBlank()
        ) {

            throw new IllegalStateException(
                    "TWILIO_WHATSAPP_FROM is not configured."
            );
        }

        String from =
                normalizeWhatsAppNumber(
                        whatsappFrom
                );

        String to =
                normalizeWhatsAppNumber(
                        phoneNumber
                );

        sendMessage(
                from,
                to,
                message
        );
    }

    private void sendMessage(
            String from,
            String to,
            String message
    ) throws IOException, InterruptedException {

        String url =
                "https://api.twilio.com/2010-04-01/Accounts/"
                        + accountSid
                        + "/Messages.json";

        String form =
                "From="
                        + encode(from)
                        + "&To="
                        + encode(to)
                        + "&Body="
                        + encode(message);

        String credentials =
                accountSid
                        + ":"
                        + authToken;

        String basicAuth =
                Base64.getEncoder()
                        .encodeToString(
                                credentials.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        );

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(
                                URI.create(url)
                        )
                        .header(
                                "Authorization",
                                "Basic " + basicAuth
                        )
                        .header(
                                "Content-Type",
                                "application/x-www-form-urlencoded"
                        )
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(form)
                        )
                        .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (
                response.statusCode() < 200
                        || response.statusCode() >= 300
        ) {

            throw new IOException(
                    "Twilio notification failed. HTTP "
                            + response.statusCode()
                            + ": "
                            + response.body()
            );
        }
    }

    private String normalizeWhatsAppNumber(
            String number
    ) {

        if (
                number == null
                        || number.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "Phone number cannot be empty."
            );
        }

        String value =
                number.trim();

        if (
                !value.startsWith(
                        "whatsapp:"
                )
        ) {

            value =
                    "whatsapp:"
                            + value;
        }

        return value;
    }

    private String encode(
            String value
    ) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }
}