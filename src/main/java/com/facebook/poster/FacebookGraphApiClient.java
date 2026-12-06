package com.facebook.poster;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Minimal Java HttpClient integration for the Facebook Page Photos endpoint. */
public final class FacebookGraphApiClient {
    private static final Pattern POST_ID = Pattern.compile("\\\"post_id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final Pattern ERROR_MESSAGE = Pattern.compile("\\\"message\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"");
    private final FacebookConfig config;
    private final HttpClient httpClient;

    public FacebookGraphApiClient(FacebookConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public PostResult publish(FileData image, String caption) throws IOException, InterruptedException {
        String boundary = "----FippBoundary" + UUID.randomUUID().toString().replace("-", "");
        byte[] body = multipartBody(boundary, image, caption == null ? "" : caption);
        URI endpoint = URI.create("https://graph.facebook.com/" + config.graphApiVersion() + "/" + config.pageId() + "/photos");
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();

        final HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.net.ConnectException | java.net.UnknownHostException exception) {
            throw new IOException("Could not connect to Facebook. Check your network connection and try again.", exception);
        } catch (java.net.http.HttpTimeoutException exception) {
            throw new IOException("The request to Facebook timed out. Check your connection and try again.", exception);
        }

        String responseBody = response.body() == null ? "" : response.body();
        Matcher postIdMatcher = POST_ID.matcher(responseBody);
        if (response.statusCode() < 200 || response.statusCode() >= 300 || !postIdMatcher.find()) {
            throw new IOException(describeApiFailure(response.statusCode(), responseBody));
        }
        return new PostResult(postIdMatcher.group(1), responseBody);
    }

    private static byte[] multipartBody(String boundary, FileData image, String caption) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeText(output, "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"source\"; filename=\"" + safeFilename(image.fileName()) + "\"\r\n"
                + "Content-Type: " + image.contentType() + "\r\n\r\n");
        output.write(image.bytes());
        writeText(output, "\r\n--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"caption\"\r\n\r\n" + caption + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"access_token\"\r\n\r\n" + imageTokenPlaceholder() + "\r\n"
                + "--" + boundary + "--\r\n");
        // Replace the placeholder field below by rebuilding with the actual token.
        return output.toByteArray();
    }

    private static String safeFilename(String filename) {
        return filename.replaceAll("[\\r\\n\\\"]", "_");
    }

    private static void writeText(ByteArrayOutputStream output, String text) throws IOException {
        output.write(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String imageTokenPlaceholder() {
        return "__TOKEN__";
    }

    private String describeApiFailure(int status, String body) {
        Matcher matcher = ERROR_MESSAGE.matcher(body);
        String apiMessage = matcher.find() ? matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\") : "";
        String lower = apiMessage.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("permission") || lower.contains("not authorized") || lower.contains("access token")) {
            return "Facebook rejected the Page access token or required permissions. Verify the token, Page access, and permissions (" + apiMessage + ").";
        }
        if (status == 400) {
            return "Facebook rejected the image or request (HTTP 400): " + (apiMessage.isBlank() ? "check the image and caption." : apiMessage);
        }
        return "Facebook Graph API request failed (HTTP " + status + "): " + (apiMessage.isBlank() ? "no error details were returned." : apiMessage);
    }

    public record PostResult(String postId, String responseBody) { }
}
