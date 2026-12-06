# Facebook Image Poster

A small standalone Java 21 command-line application that immediately publishes one local JPG, JPEG, or PNG image with a caption to a Facebook Page. It uses Maven and the built-in Java `HttpClient`; it does not use Spring Boot or a database.

## Requirements

- JDK 21 (ensure `java -version` and `javac -version` report 21)
- Maven 3.9 or later
- A Facebook Developer app, a Facebook Page you can manage, and a valid Page access token with the required permissions
- Network access to `graph.facebook.com` over HTTPS

The application limits image files to 10 MB and checks both the filename extension and the image signature.

## Configure Facebook credentials

The project includes `src/main/resources/application.properties` with an empty Page ID and token. Set your own values there for local use, and do not commit real credentials. Alternatively, inject the three settings as environment variables (preferred for shared or automated environments):

- `FB_GRAPH_API_VERSION` (default in the properties file: `v23.0`; confirm a currently supported version in Meta's Graph API changelog)
- `FB_PAGE_ID`
- `FB_PAGE_ACCESS_TOKEN`

You can also keep a separate properties file outside the repository and set `FB_CONFIG_FILE` to its absolute path. It should contain:

```properties
facebook.graph-api-version=v23.0
facebook.page.id=YOUR_PAGE_ID
facebook.page.access-token=YOUR_PAGE_ACCESS_TOKEN
```

Environment variables override values in properties files. Do not paste tokens into source code, commit them, or share terminal output containing them. The program does not put the token in the URL or print it.

## Facebook Developer App and token setup

1. Sign in at [Meta for Developers](https://developers.facebook.com/) and create an app. Add the Facebook Login product if prompted by the current app setup flow.
2. In the app dashboard, configure the app for the intended use and add the Facebook Page/accounts needed for testing. Meta's dashboard and review requirements change; follow the current instructions for your app type.
3. Obtain a user access token for a person who has the necessary task access to the target Page. Use Meta's Graph API Explorer or your approved OAuth flow.
4. Exchange or extend the user token as appropriate, then obtain a **Page access token** for the selected Page (for example, by querying `/me/accounts` with the authorized user token). Use the Page token for this app, not an app secret or an unrelated user token.
5. Put the Page ID and Page access token into the local properties or environment variables. Treat the Page token as a password. Tokens can expire or be revoked; repeat the authorization/token process when needed.
6. In the app's permissions and review settings, verify the permissions that apply to your intended users and access level. Publishing to a Page commonly requires `pages_manage_posts`; Page discovery/management and Page token retrieval can require `pages_show_list` and/or `pages_read_engagement`. Meta may require App Review and Business Verification for permissions beyond development-mode/test access. Grant only the permissions needed and check Meta's current documentation.

This project does not perform OAuth, token exchange, or permission granting. Those steps are managed in Meta's developer tools and your authorization flow. Never share a Page access token.

## Build and run (Windows)

Open PowerShell or Command Prompt at the project folder:

```powershell
mvn clean package
java -jar target\facebook-image-poster-1.0.0.jar
```

Enter the image path and caption when prompted. Paths containing spaces are supported when pasted at the prompt. Or pass both as command-line arguments:

```powershell
java -jar target\facebook-image-poster-1.0.0.jar "C:\Users\You\Pictures\announcement.png" "Our new announcement"
```

For a PowerShell session, environment variables can be set like this:

```powershell
$env:FB_PAGE_ID = "YOUR_PAGE_ID"
$env:FB_PAGE_ACCESS_TOKEN = "YOUR_PAGE_ACCESS_TOKEN"
$env:FB_GRAPH_API_VERSION = "v23.0"
java -jar target\facebook-image-poster-1.0.0.jar "C:\Users\You\Pictures\announcement.png" "Our new announcement"
```

The app prints the successful response and Facebook Post ID. The post is submitted immediately; there is no scheduling or additional posting functionality.

## Import into Eclipse or Spring Tool Suite

1. Install/configure JDK 21 and Maven.
2. Choose **File → Import → Maven → Existing Maven Projects**.
3. Select this project directory and finish the import.
4. Configure `src/main/resources/application.properties` or environment variables, then run `com.facebook.poster.Main` as a Java application. The same Maven build can be started from the IDE.

## Request and response

The app sends a multipart HTTPS request to:

```text
POST https://graph.facebook.com/{GRAPH_API_VERSION}/{PAGE_ID}/photos
Content-Type: multipart/form-data
```

Multipart fields are `source` (local image bytes), `caption`, and `access_token`. A successful response commonly resembles:

```json
{"id":"PHOTO_ID","post_id":"PAGE_POST_ID"}
```

The exact response fields may vary by Graph API version. The program requires `post_id` to report successful publishing and prints the full response returned by Facebook.

## Validation and errors

- Missing, unreadable, empty, unsupported, corrupt/signature-mismatched, or over-limit image: rejected before the request.
- Missing configuration or malformed Page ID/API version: reported before connecting.
- Token or permission problems: reports a Facebook authorization/permission hint and the API's error message.
- Facebook HTTP/API errors: reports the HTTP status and API message when available.
- DNS, connection, and timeout failures: reported without exposing credentials.

A successful HTTP response without a `post_id` is treated as an API failure. Check the returned error and Meta app permissions if publishing is rejected.

## ZIP download

GitHub provides a ZIP archive of the complete repository from **Code → Download ZIP**. The project is also available as the repository archive at `https://github.com/akashm199/FIPP/archive/refs/heads/main.zip`. This ZIP contains the source project, not the compiled JAR; build it with `mvn clean package`.
