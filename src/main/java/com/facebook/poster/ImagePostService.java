package com.facebook.poster;

import java.io.IOException;

/** Keeps the application's single image-publishing operation separate from the CLI. */
public final class ImagePostService {
    private final FacebookGraphApiClient client;

    public ImagePostService(FacebookGraphApiClient client) {
        this.client = client;
    }

    public FacebookGraphApiClient.PostResult publish(FileData image, String caption) throws IOException, InterruptedException {
        if (image == null) {
            throw new IllegalArgumentException("Select an image file before publishing.");
        }
        return client.publish(image, caption == null ? "" : caption);
    }
}
