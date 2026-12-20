package com.grg.autovoter.v2;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;
import java.util.Collections;

public class MainActivity extends Activity {

    private static final String TAG = "GRG_API_READ";

    private static final String API_URL =
        "https://api.gurushots.com/rest_mobile/get_my_active_challenges";

    private static final int BG = Color.rgb(13, 13, 15);
    private static final int CARD = Color.rgb(27, 27, 31);
    private static final int GOLD = Color.rgb(201, 162, 39);
    private static final int WHITE = Color.rgb(245, 245, 245);
    private static final int MUTED = Color.rgb(165, 165, 170);

    private WebView webView;
    private LinearLayout nativeContainer;
    private LinearLayout challengeList;
    private TextView statusText;
    private TextView countText;

    private String sessionToken;

    private final Handler handler =
        new Handler(Looper.getMainLooper());

    private final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    private final AtomicBoolean requestInProgress =
        new AtomicBoolean(false);

    
    private final Set<Long> voteAttemptedChallengeIds =
        Collections.synchronizedSet(new HashSet<>());
private int cookieChecks = 0;
    private boolean cookieCheckScheduled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        CookieManager.getInstance().setAcceptCookie(true);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(false);
        webView.getSettings().setSupportMultipleWindows(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                if (url != null && url.startsWith("https://")) {
                    handler.postDelayed(
                        () -> checkSessionAndFetch(),
                        1500
                    );
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient());

        root.addView(webView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ));

        nativeContainer = new LinearLayout(this);
        nativeContainer.setOrientation(LinearLayout.VERTICAL);
        nativeContainer.setBackgroundColor(BG);
        nativeContainer.setVisibility(View.GONE);

        root.addView(nativeContainer, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ));

        setContentView(root);

        webView.loadUrl("https://www.gurushots.com");
    }

    private void checkSessionAndFetch() {
        if (sessionToken != null) return;

        CookieManager cookieManager = CookieManager.getInstance();

        String wwwCookies = cookieManager.getCookie("https://www.gurushots.com");
        String rootCookies = cookieManager.getCookie("https://gurushots.com");

        String token = extractToken(wwwCookies);

        if (token == null || token.isEmpty()) {
            token = extractToken(rootCookies);
        }

        if (token == null || token.isEmpty()) {
            cookieChecks++;
            Log.i(TAG, "SESSION_TOKEN_PRESENT=false; check=" + cookieChecks);

            if (!cookieCheckScheduled) {
                cookieCheckScheduled = true;
                handler.postDelayed(() -> {
                    cookieCheckScheduled = false;
                    checkSessionAndFetch();
                }, 2000);
            }
            return;
        }

        sessionToken = token;

        Log.i(TAG, "SESSION_TOKEN_PRESENT=true");

        fetchActiveChallenges();
    }

    private String extractToken(String cookieHeader) {
        if (cookieHeader == null) return null;

        for (String item : cookieHeader.split(";")) {
            String cookie = item.trim();
            int separator = cookie.indexOf('=');

            if (separator <= 0) continue;

            String name = cookie.substring(0, separator).trim();

            if ("gs_t".equals(name)) {
                return Uri.decode(
                    cookie.substring(separator + 1).trim()
                );
            }
        }

        return null;
    }

    private void fetchActiveChallenges() {
        if (sessionToken == null || sessionToken.isEmpty()) return;

        if (!requestInProgress.compareAndSet(false, true)) return;

        runOnUiThread(() -> {
            if (statusText != null) {
                statusText.setText("Refreshing challenges...");
            }
        });

        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(API_URL);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setUseCaches(false);

                connection.setRequestProperty("Accept", "*/*");
                connection.setRequestProperty(
                    "Content-Type",
                    "application/x-www-form-urlencoded; charset=utf-8"
                );
                connection.setRequestProperty("X-Device", "iPhone");
                connection.setRequestProperty(
                    "X-Requested-With",
                    "XMLHttpRequest"
                );
                connection.setRequestProperty("X-Model", "iPhone 15 Pro");
                connection.setRequestProperty(
                    "Accept-Language",
                    "en-SE;q=1.0, sv-SE;q=0.9, fr-SE;q=0.8, es-SE;q=0.7"
                );
                connection.setRequestProperty("X-API-Version", "20");
                connection.setRequestProperty("X-Env", "IOS");
                connection.setRequestProperty(
                    "User-Agent",
                    "GuruShotsIOS/2.41.9 (com.grushots.app; build:511; iOS 16.7.11) Alamofire/5.10.2"
                );
                connection.setRequestProperty("X-App-Version", "2.41.9");
                connection.setRequestProperty("X-Brand", "Apple");
                connection.setRequestProperty("X-Token", sessionToken);

                try (OutputStream output = connection.getOutputStream()) {
                    output.flush();
                }

                int responseCode = connection.getResponseCode();

                InputStream stream = responseCode >= 200 && responseCode < 400
                    ? connection.getInputStream()
                    : connection.getErrorStream();

                if (stream == null) {
                    throw new Exception("Empty API response");
                }

                byte[] bytes;

                try (InputStream input = stream) {
                    bytes = input.readAllBytes();
                }

                Log.i(TAG, "HTTP_STATUS=" + responseCode
                    + "; RESPONSE_BYTES=" + bytes.length);

                if (responseCode < 200 || responseCode >= 300) {
                    throw new Exception("HTTP error " + responseCode);
                }

                JSONObject json = new JSONObject(
                    new String(bytes, StandardCharsets.UTF_8)
                );

                JSONArray challenges = json.optJSONArray("challenges");

                if (challenges == null) {
                    throw new Exception("Challenge array missing");
                }

                Log.i(TAG, "ACTIVE_CHALLENGE_COUNT=" + challenges.length());


                runOnUiThread(() -> renderChallengeList(challenges));

            } catch (Exception exception) {
                Log.e(TAG, "API_READ_RESULT=ERROR; TYPE="
                    + exception.getClass().getSimpleName());

                runOnUiThread(() -> {
                    if (statusText != null) {
                        statusText.setText(
                            "Unable to refresh. Check your connection."
                        );
                    }
                });

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }

                requestInProgress.set(false);
            }
        });
    }

    private long getRemainingSeconds(JSONObject challenge) {
        JSONObject timeLeft = challenge.optJSONObject("time_left");

        if (timeLeft == null) return Long.MAX_VALUE;

        int days = timeLeft.optInt("days", -1);
        int hours = timeLeft.optInt("hours", -1);
        int minutes = timeLeft.optInt("minutes", -1);
        int seconds = timeLeft.optInt("seconds", -1);

        if (days < 0 || hours < 0 || minutes < 0 || seconds < 0) {
            return Long.MAX_VALUE;
        }

        return ((long) days * 86400L)
            + ((long) hours * 3600L)
            + ((long) minutes * 60L)
            + seconds;
    }
    private void renderChallengeList(JSONArray challenges) {
        nativeContainer.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(20, 22, 20, 12);
        header.setBackgroundColor(BG);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = makeText("GRG AUTOVOTER", 21, GOLD, true);
        titleRow.addView(title, new LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1
        ));

        Button coffeeButton = new Button(this);
        coffeeButton.setText("BUY ME A COFFEE");
        coffeeButton.setTextColor(Color.BLACK);
        coffeeButton.setTextSize(11);
        coffeeButton.setTypeface(null, Typeface.BOLD);
        coffeeButton.setPadding(16, 0, 16, 0);
        coffeeButton.setMinWidth(180);
        coffeeButton.setBackgroundTintList(ColorStateList.valueOf(GOLD));
        coffeeButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://ko-fi.com/grgautovoter")
            );
            startActivity(intent);
        });

        titleRow.addView(coffeeButton);
        header.addView(titleRow);

        TextView subtitle = makeText(
            "Active challenges",
            15,
            WHITE,
            true
        );
        header.addView(subtitle);

        countText = makeText(
            challenges.length() + " active challenges",
            13,
            MUTED,
            false
        );
        header.addView(countText);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(20, 4, 20, 10);

        statusText = makeText("Connected", 13, MUTED, false);

        toolbar.addView(statusText, new LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1
        ));

        Button refreshButton = new Button(this);
        refreshButton.setText("REFRESH");
        refreshButton.setTextColor(Color.BLACK);
        refreshButton.setTextSize(12);
        refreshButton.setTypeface(null, Typeface.BOLD);
        refreshButton.setBackgroundTintList(
            ColorStateList.valueOf(GOLD)
        );
        refreshButton.setOnClickListener(v -> fetchActiveChallenges());

        toolbar.addView(refreshButton);

        Button closeButton = new Button(this);
        closeButton.setText("CLOSE");
        closeButton.setTextColor(Color.WHITE);
        closeButton.setTextSize(12);
        closeButton.setTypeface(null, Typeface.BOLD);
        closeButton.setBackgroundTintList(
            ColorStateList.valueOf(Color.rgb(150, 45, 45))
        );
        closeButton.setOnClickListener(v -> finishAndRemoveTask());

        LinearLayout.LayoutParams closeParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        closeParams.leftMargin = 8;
        toolbar.addView(closeButton, closeParams);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);

        challengeList = new LinearLayout(this);
        challengeList.setOrientation(LinearLayout.VERTICAL);
        challengeList.setPadding(14, 4, 14, 20);

        java.util.List<JSONObject> sortedChallenges =
            new java.util.ArrayList<>();

        for (int i = 0; i < challenges.length(); i++) {
            JSONObject challenge = challenges.optJSONObject(i);

            if (challenge != null) {
                sortedChallenges.add(challenge);
            }
        }

        Collections.sort(sortedChallenges, (first, second) ->
            Long.compare(
                getRemainingSeconds(first),
                getRemainingSeconds(second)
            )
        );

        for (JSONObject challenge : sortedChallenges) {
            challengeList.addView(createChallengeCard(challenge));
        }

        scrollView.addView(challengeList);

        nativeContainer.addView(header);
        nativeContainer.addView(toolbar);
        nativeContainer.addView(scrollView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1
        ));

        webView.setVisibility(View.GONE);
        nativeContainer.setVisibility(View.VISIBLE);

        statusText.setText("Connected");
    }

    private View createChallengeCard(JSONObject challenge) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 15, 16, 15);

        GradientDrawable background = new GradientDrawable();
        background.setColor(CARD);
        background.setCornerRadius(18);
        background.setStroke(1, Color.rgb(54, 54, 59));
        card.setBackground(background);

        String title = challenge.optString("title", "Untitled challenge");

        TextView titleView = makeText(title, 17, WHITE, true);
        card.addView(titleView);

        TextView details = makeText(
            challenge.optInt("players", 0) + " players  ·  "
                + challenge.optInt("entries", 0) + " entries",
            12,
            MUTED,
            false
        );

        LinearLayout.LayoutParams detailsParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        detailsParams.topMargin = 5;
        card.addView(details, detailsParams);

        JSONObject member = challenge.optJSONObject("member");
        JSONObject ranking = member == null
            ? null : member.optJSONObject("ranking");

        JSONObject exposure = ranking == null
            ? null : ranking.optJSONObject("exposure");

        JSONObject total = ranking == null
            ? null : ranking.optJSONObject("total");

        int exposureFactor = exposure == null
            ? -1 : exposure.optInt("exposure_factor", -1);

        int voteExposureFactor = exposure == null
            ? -1 : exposure.optInt("vote_exposure_factor", -1);

        double voteRatio = exposure == null
            ? 0 : exposure.optDouble("vote_ratio", 0);

        int votes = total == null ? -1 : total.optInt("votes", -1);
        int rank = total == null ? -1 : total.optInt("rank", -1);

        String exposureText = exposureFactor >= 0
            ? "Exposure: " + exposureFactor + "%"
            : "Exposure: unavailable";

        TextView exposureView = makeText(
            exposureText,
            16,
            GOLD,
            true
        );

        LinearLayout.LayoutParams exposureParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        exposureParams.topMargin = 13;
        card.addView(exposureView, exposureParams);
        JSONObject timeLeft = challenge.optJSONObject("time_left");
        String timeLeftText = "Time left: unavailable";

        if (timeLeft != null) {
            int daysLeft = timeLeft.optInt("days", -1);
            int hoursLeft = timeLeft.optInt("hours", -1);
            int minutesLeft = timeLeft.optInt("minutes", -1);

            if (daysLeft >= 0 && hoursLeft >= 0 && minutesLeft >= 0) {
                String remaining;

                if (daysLeft > 0) {
                    remaining = daysLeft + "d " + hoursLeft + "h";
                } else if (hoursLeft > 0) {
                    remaining = hoursLeft + "h " + minutesLeft + "m";
                } else if (minutesLeft > 0) {
                    remaining = minutesLeft + "m";
                } else {
                    remaining = "Less than 1m";
                }

                timeLeftText = "Time left: " + remaining;
            }
        }

        TextView timeLeftView = makeText(
            timeLeftText,
            13,
            WHITE,
            false
        );

        LinearLayout.LayoutParams timeLeftParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        timeLeftParams.topMargin = 4;
        card.addView(timeLeftView, timeLeftParams);

        String voteDetails = "Vote exposure: "
            + (voteExposureFactor >= 0
                ? voteExposureFactor + "%" : "N/A")
            + "   ·   Ratio: "
            + (voteRatio > 0
                ? String.format(Locale.US, "%.2f", voteRatio) : "N/A");

        TextView voteView = makeText(
            voteDetails,
            13,
            WHITE,
            false
        );

        LinearLayout.LayoutParams voteParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        voteParams.topMargin = 5;
        card.addView(voteView, voteParams);

        String rankingText =
            (votes >= 0 ? "Votes: " + votes : "Votes: N/A")
            + "   ·   "
            + (rank >= 0 ? "Rank: #" + rank : "Rank: N/A");

        TextView rankingView = makeText(
            rankingText,
            12,
            MUTED,
            false
        );

        LinearLayout.LayoutParams rankingParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        rankingParams.topMargin = 5;
        card.addView(rankingView, rankingParams);

        TextView voteDataStatus = makeText(
            "Voting data not checked",
            12,
            MUTED,
            false
        );

        LinearLayout.LayoutParams checkStatusParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        checkStatusParams.topMargin = 10;
        card.addView(voteDataStatus, checkStatusParams);

        Button checkVoteButton = new Button(this);
        checkVoteButton.setText("VOTE");
        checkVoteButton.setTextColor(Color.BLACK);
        checkVoteButton.setTextSize(11);
        checkVoteButton.setTypeface(null, Typeface.BOLD);
        checkVoteButton.setBackgroundTintList(
            ColorStateList.valueOf(GOLD)
        );

        LinearLayout.LayoutParams checkButtonParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        checkButtonParams.topMargin = 5;

        checkVoteButton.setOnClickListener(v ->
            submitManualVote(challenge, checkVoteButton, voteDataStatus)
        );

        card.addView(checkVoteButton, checkButtonParams);

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );

        cardParams.bottomMargin = 12;

        card.setLayoutParams(cardParams);

        return card;
    }

    private JSONObject postWebForm(
        String endpoint,
        String formBody
    ) throws Exception {

        HttpURLConnection connection = null;

        try {
            URL url = new URL("https://api.gurushots.com" + endpoint);
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);
            connection.setUseCaches(false);

            connection.setRequestProperty("Accept",
                "application/json, text/plain, */*");
            connection.setRequestProperty("Content-Type",
                "application/x-www-form-urlencoded");
            connection.setRequestProperty("X-API-Version", "13");
            connection.setRequestProperty("X-Env", "WEB");
            connection.setRequestProperty("X-Requested-With",
                "XMLHttpRequest");
            connection.setRequestProperty("X-TOKEN", sessionToken);

            byte[] body = formBody.getBytes(StandardCharsets.UTF_8);

            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
                output.flush();
            }

            int status = connection.getResponseCode();

            InputStream stream = status >= 200 && status < 400
                ? connection.getInputStream()
                : connection.getErrorStream();

            if (stream == null) {
                throw new Exception("HTTP " + status + ": empty response");
            }

            byte[] responseBytes;
            try (InputStream input = stream) {
                responseBytes = input.readAllBytes();
            }

            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status);
            }

            return new JSONObject(
                new String(responseBytes, StandardCharsets.UTF_8)
            );

        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private String encodeFormValue(String value) throws Exception {
        return URLEncoder.encode(value, "UTF-8");
    }

    private void submitManualVote(
        JSONObject listChallenge,
        Button button,
        TextView resultView
    ) {
        if (sessionToken == null || sessionToken.isEmpty()) {
            resultView.setText("Session unavailable. Refresh login.");
            return;
        }

        if (!requestInProgress.compareAndSet(false, true)) {
            resultView.setText("Another API request is in progress.");
            return;
        }

        button.setEnabled(false);
        button.setText("PREPARING...");

        executor.execute(() -> {
            String result;
            String stage = "get_challenge";
            long challengeId = 0;
            boolean confirmed = false;

            try {
                String slug = listChallenge.optString("url", "");

                if (slug.isEmpty() || !slug.matches("[a-zA-Z0-9-]+")) {
                    throw new Exception("Invalid challenge URL.");
                }

                JSONObject challengeResponse = postWebForm(
                    "/rest/get_challenge",
                    "challenge_url=" + encodeFormValue(slug)
                );

                JSONObject challenge = challengeResponse.optJSONObject("challenge");

                if (!challengeResponse.optBoolean("success", false)
                    || challenge == null
                    || challenge.optLong("id", 0) <= 0) {
                    throw new Exception("Challenge data was not confirmed.");
                }

                challengeId = challenge.optLong("id");

                if (voteAttemptedChallengeIds.contains(challengeId)) {
                    throw new Exception(
                        "A previous submission was not confirmed. Do not retry this challenge in this session."
                    );
                }

                String challengeUrl = challenge.optString("url", slug);

                stage = "get_vote_data";

                JSONObject voteResponse = postWebForm(
                    "/rest/get_vote_data",
                    "c_id=" + challengeId
                        + "&url=" + encodeFormValue(challengeUrl)
                );

                if (!voteResponse.optBoolean("success", false)) {
                    throw new Exception("Voting data request was rejected.");
                }

                JSONObject voting = voteResponse.optJSONObject("voting");
                JSONObject exposure = voting == null
                    ? null : voting.optJSONObject("exposure");
                JSONArray images = voteResponse.optJSONArray("images");

                int imageCount = images == null ? 0 : images.length();
                int voteLimit = voting == null ? 0 : voting.optInt("vote_limit", 0);
                int imagesLimit = voting == null ? 0 : voting.optInt("images_limit", 0);

                boolean votingOpen = voting != null
                    && voting.optBoolean("is_voting_open", false);

                JSONObject member = challengeResponse.optJSONObject("member");
                boolean joined = member != null
                    && member.optBoolean("is_joined", false);

                double exposureFactor = exposure == null
                    ? -1 : exposure.optDouble("exposure_factor", -1);
                double voteRatio = exposure == null
                    ? 0 : exposure.optDouble("vote_ratio", 0);

                if (!joined) throw new Exception("You have not joined this challenge.");
                if (!votingOpen) throw new Exception("Voting is closed.");
                if (!Double.isFinite(exposureFactor)
                    || !Double.isFinite(voteRatio)
                    || exposureFactor < 0
                    || voteRatio <= 0) {
                    throw new Exception("Invalid exposure or vote ratio.");
                }
                if (exposureFactor >= 100.0) {
                    throw new Exception("Exposure target already reached.");
                }

                java.util.ArrayList<String> eligibleTokens = new java.util.ArrayList<>();
                java.util.HashSet<String> seenTokens = new java.util.HashSet<>();

                int adultExcluded = 0;
                int invalidExcluded = 0;
                int duplicateExcluded = 0;

                if (images != null) {
                    for (int i = 0; i < images.length(); i++) {
                        JSONObject image = images.optJSONObject(i);

                        if (image == null) {
                            invalidExcluded++;
                            continue;
                        }

                        if (image.optBoolean("adult", false)) {
                            adultExcluded++;
                            continue;
                        }

                        String token = image.optString("token", "").trim();

                        if (token.isEmpty()) {
                            invalidExcluded++;
                            continue;
                        }

                        if (!seenTokens.add(token)) {
                            duplicateExcluded++;
                            continue;
                        }

                        eligibleTokens.add(token);
                    }
                }

                int allowedVotes = Math.min(Math.max(0, voteLimit), 200);

                if (imagesLimit > 0) {
                    allowedVotes = Math.min(allowedVotes, imagesLimit);
                }

                allowedVotes = Math.min(allowedVotes, eligibleTokens.size());

                int estimatedVotes = (int) Math.ceil(
                    Math.max(0.0, 100.0 - exposureFactor) / voteRatio
                );

                java.util.Collections.shuffle(eligibleTokens);

                int selectedVotes = Math.min(estimatedVotes, allowedVotes);

                if (selectedVotes <= 0) {
                    throw new Exception("No eligible votes available.");
                }

                java.util.ArrayList<String> selectedTokens =
                    new java.util.ArrayList<>(
                        eligibleTokens.subList(0, selectedVotes)
                    );

                if (selectedTokens.size() > 200
                    || selectedTokens.size() > voteLimit
                    || new java.util.HashSet<>(selectedTokens).size()
                        != selectedTokens.size()) {
                    throw new Exception("Vote list validation failed.");
                }

                // Lock this challenge before the one-shot request.
                voteAttemptedChallengeIds.add(challengeId);

                stage = "submit_votes";
                runOnUiThread(() -> button.setText("SUBMITTING..."));

                JSONObject submitResult = submitVotesOnce(
                    challengeId,
                    selectedTokens,
                    allowedVotes
                );

                int httpStatus = submitResult.optInt("_http_status", 0);
                JSONObject responseData = submitResult.optJSONObject("_response");

                if (httpStatus < 200 || httpStatus >= 300
                    || responseData == null
                    || !responseData.optBoolean("success", false)) {
                    throw new Exception(
                        "GuruShots did not confirm the votes. No retry will be attempted."
                    );
                }

                confirmed = true;

                result = "VOTES CONFIRMED"
                    + "\nSubmitted: " + selectedTokens.size()
                    + "\nPrevious exposure: " + exposureFactor + "%"
                    + "\nEstimated votes: " + estimatedVotes
                    + "\nEligible images: " + eligibleTokens.size()
                    + "\nAdult excluded: " + adultExcluded
                    + "\nInvalid excluded: " + invalidExcluded
                    + "\nDuplicates excluded: " + duplicateExcluded
                    + "\nRefreshing challenge list...";

                Log.i(TAG, "VOTE_SUBMIT=CONFIRMED"
                    + "; CHALLENGE_ID=" + challengeId
                    + "; SUBMITTED=" + selectedTokens.size()
                    + "; HTTP_STATUS=" + httpStatus);

            } catch (Exception exception) {
                result = "VOTE NOT CONFIRMED at " + stage
                    + ": " + exception.getMessage()
                    + (stage.equals("submit_votes")
                        ? "\nDo not submit again."
                        : "");

                Log.e(TAG, "VOTE_SUBMIT=NOT_CONFIRMED"
                    + "; STAGE=" + stage
                    + "; CHALLENGE_ID=" + challengeId
                    + "; TYPE=" + exception.getClass().getSimpleName());
            }

            final String displayResult = result;
            final boolean wasConfirmed = confirmed;
            final long completedChallengeId = challengeId;

            runOnUiThread(() -> {
                resultView.setText(displayResult);
                button.setText("VOTE");
                button.setEnabled(true);
                requestInProgress.set(false);

                if (wasConfirmed) {
                    voteAttemptedChallengeIds.remove(completedChallengeId);
                    fetchActiveChallenges();
                }
            });
        });
    }

    private JSONObject submitVotesOnce(
        long challengeId,
        java.util.ArrayList<String> tokens,
        int voteLimit
    ) throws Exception {

        if (challengeId <= 0
            || tokens == null
            || tokens.isEmpty()
            || tokens.size() > 200
            || tokens.size() > voteLimit
            || new java.util.HashSet<>(tokens).size() != tokens.size()) {
            throw new Exception("Invalid submission parameters.");
        }

        StringBuilder form = new StringBuilder();
        form.append("c_id=").append(challengeId);
        form.append("&c_token=");

        for (int i = 0; i < tokens.size(); i++) {
            String encoded = encodeFormValue(tokens.get(i));
            form.append("&tokens[").append(i).append("]=").append(encoded);
            form.append("&viewed_tokens[").append(i).append("]=").append(encoded);
        }

        HttpURLConnection connection = null;

        try {
            URL url = new URL("https://api.gurushots.com/rest/submit_votes");
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);
            connection.setUseCaches(false);

            connection.setRequestProperty(
                "Accept",
                "application/json, text/plain, */*"
            );
            connection.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded"
            );
            connection.setRequestProperty("X-API-Version", "13");
            connection.setRequestProperty("X-Env", "WEB");
            connection.setRequestProperty(
                "X-Requested-With",
                "XMLHttpRequest"
            );
            connection.setRequestProperty("X-TOKEN", sessionToken);

            byte[] body = form.toString().getBytes(StandardCharsets.UTF_8);

            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
                output.flush();
            }

            int status = connection.getResponseCode();

            InputStream stream = status >= 200 && status < 400
                ? connection.getInputStream()
                : connection.getErrorStream();

            if (stream == null) {
                throw new Exception(
                    "Submission response unavailable. Outcome uncertain; do not retry."
                );
            }

            byte[] responseBytes;

            try (InputStream input = stream) {
                responseBytes = input.readAllBytes();
            }

            JSONObject responseData = new JSONObject(
                new String(responseBytes, StandardCharsets.UTF_8)
            );

            JSONObject result = new JSONObject();
            result.put("_http_status", status);
            result.put("_response", responseData);

            return result;

        } finally {
            if (connection != null) connection.disconnect();
        }
    }
    private TextView makeText(
        String value,
        int size,
        int color,
        boolean bold
    ) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER_VERTICAL);

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    @Override
    public void onBackPressed() {
        if (nativeContainer != null
            && nativeContainer.getVisibility() == View.VISIBLE) {
            super.onBackPressed();
            return;
        }

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}


