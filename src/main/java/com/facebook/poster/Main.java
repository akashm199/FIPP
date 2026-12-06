package com.facebook.poster;

import java.io.Console;
import java.util.Scanner;

/** Command-line entry point for publishing a single Page photo. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        try {
            FacebookConfig config = FacebookConfig.load();
            String imagePath;
            String caption;

            if (args.length >= 1) {
                imagePath = args[0];
                caption = args.length >= 2 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "";
            } else {
                Scanner scanner = new Scanner(System.in);
                System.out.print("Image file path: ");
                imagePath = scanner.nextLine().trim();
                System.out.print("Caption: ");
                caption = scanner.nextLine();
            }

            FileData image = FileData.fromPath(imagePath);
            ImagePostService service = new ImagePostService(new FacebookGraphApiClient(config));
            FacebookGraphApiClient.PostResult result = service.publish(image, caption);

            System.out.println("Image published successfully.");
            System.out.println("Facebook Post ID: " + result.postId());
            System.out.println("Facebook API response: " + result.responseBody());
        } catch (Exception exception) {
            // Deliberately print only sanitized, user-facing errors. Never print configuration or request data.
            System.err.println("Publishing failed: " + exception.getMessage());
            System.exit(1);
        }
    }
}
