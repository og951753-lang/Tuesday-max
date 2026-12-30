package com.tuesday.max;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_MIC = 41;
    private static final int REQUEST_SPEECH = 42;

    private TextView status;
    private TextView conversation;
    private Button micButton;
    private Button languageButton;
    private EditText messageInput;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean isListening = false;
    private String language = "hi";

    private final int background = Color.rgb(9, 14, 27);
    private final int panel = Color.rgb(19, 28, 46);
    private final int accent = Color.rgb(93, 220, 202);
    private final int muted = Color.rgb(157, 174, 197);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        getWindow().getDecorView().setSystemUiVisibility(0);

        buildScreen();
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                ttsReady = true;
                setSpeechLanguage();
            }
        });

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
        } else {
            setStatus("READY • TAP TO TALK");
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(18), dp(22), dp(20));
        root.setBackgroundColor(background);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);

        TextView heading = new TextView(this);
        heading.setText("TUESDAY MAX");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(23);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        brand.addView(heading);

        TextView subtitle = new TextView(this);
        subtitle.setText("YOUR PERSONAL VOICE ASSISTANT");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(10);
        subtitle.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-2, -2);
        subParams.topMargin = dp(4);
        brand.addView(subtitle, subParams);

        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        TextView version = new TextView(this);
        version.setText("V2 • BETA");
        version.setTextColor(accent);
        version.setTextSize(10);
        version.setTypeface(Typeface.DEFAULT_BOLD);
        version.setPadding(dp(11), dp(7), dp(11), dp(7));
        version.setBackground(roundRect(panel, dp(20)));
        header.addView(version);
        root.addView(header);

        status = new TextView(this);
        status.setText("STARTING TUESDAY…");
        status.setTextColor(accent);
        status.setTextSize(11);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setLetterSpacing(0.08f);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(13), dp(12), dp(13));
        status.setBackground(roundRect(panel, dp(14)));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(25);
        root.addView(status, statusParams);

        TextView chatTitle = new TextView(this);
        chatTitle.setText("CONVERSATION");
        chatTitle.setTextColor(muted);
        chatTitle.setTextSize(11);
        chatTitle.setTypeface(Typeface.DEFAULT_BOLD);
        chatTitle.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(22);
        titleParams.bottomMargin = dp(10);
        root.addView(chatTitle, titleParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(roundRect(panel, dp(18)));
        conversation = new TextView(this);
        conversation.setText("TUESDAY\nHello! I'm ready when you are. Tap the microphone to speak.\n");
        conversation.setTextColor(Color.WHITE);
        conversation.setTextSize(15);
        conversation.setLineSpacing(dp(5), 1.0f);
        conversation.setPadding(dp(17), dp(17), dp(17), dp(17));
        scroll.addView(conversation);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout messageRow = new LinearLayout(this);
        messageRow.setOrientation(LinearLayout.HORIZONTAL);
        messageRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams messageRowParams =
                new LinearLayout.LayoutParams(-1, dp(52));
        messageRowParams.topMargin = dp(12);

        messageInput = new EditText(this);
        messageInput.setSingleLine(true);
        messageInput.setTextColor(Color.WHITE);
        messageInput.setHintTextColor(muted);
        messageInput.setHint("Type a message…");
        messageInput.setTextSize(14);
        messageInput.setPadding(dp(14), 0, dp(10), 0);
        messageInput.setBackground(roundRect(panel, dp(14)));
        messageRow.addView(messageInput, new LinearLayout.LayoutParams(0, -1, 1));

        Button sendButton = new Button(this);
        sendButton.setText("SEND");
        sendButton.setTextColor(background);
        sendButton.setTextSize(12);
        sendButton.setTypeface(Typeface.DEFAULT_BOLD);
        sendButton.setAllCaps(false);
        sendButton.setBackground(roundRect(accent, dp(14)));
        LinearLayout.LayoutParams sendParams =
                new LinearLayout.LayoutParams(dp(76), -1);
        sendParams.leftMargin = dp(8);
        messageRow.addView(sendButton, sendParams);
        sendButton.setOnClickListener(v -> sendTypedMessage());
        messageInput.setOnEditorActionListener((v, actionId, event) -> {
            sendTypedMessage();
            return true;
        });
        root.addView(messageRow, messageRowParams);

        TextView prompt = new TextView(this);
        prompt.setText("TAP BELOW AND START SPEAKING");
        prompt.setTextColor(muted);
        prompt.setTextSize(10);
        prompt.setLetterSpacing(0.1f);
        prompt.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams promptParams = new LinearLayout.LayoutParams(-1, -2);
        promptParams.topMargin = dp(18);
        promptParams.bottomMargin = dp(10);
        root.addView(prompt, promptParams);

        micButton = new Button(this);
        micButton.setText("🎙   TALK TO TUESDAY");
        micButton.setTextColor(background);
        micButton.setTextSize(15);
        micButton.setTypeface(Typeface.DEFAULT_BOLD);
        micButton.setAllCaps(false);
        micButton.setBackground(roundRect(accent, dp(16)));
        micButton.setPadding(dp(12), dp(7), dp(12), dp(7));
        micButton.setOnClickListener(v -> startListening());
        root.addView(micButton, new LinearLayout.LayoutParams(-1, dp(55)));

        languageButton = new Button(this);
        languageButton.setText("LANGUAGE  •  हिन्दी");
        languageButton.setTextColor(Color.WHITE);
        languageButton.setTextSize(12);
        languageButton.setAllCaps(false);
        languageButton.setBackground(roundRect(panel, dp(14)));
        languageButton.setOnClickListener(v -> {
            language = language.equals("hi") ? "en" : "hi";
            updateLanguageButton();
            setSpeechLanguage();
            addLine("SYSTEM", language.equals("hi")
                    ? "भाषा हिन्दी चुनी गई।" : "English selected.");
        });
        LinearLayout.LayoutParams langParams = new LinearLayout.LayoutParams(-1, dp(46));
        langParams.topMargin = dp(10);
        root.addView(languageButton, langParams);

        setContentView(root);
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void updateLanguageButton() {
        if (languageButton != null) {
            languageButton.setText(language.equals("hi")
                    ? "LANGUAGE  •  हिन्दी" : "LANGUAGE  •  ENGLISH");
        }
    }

    private void setStatus(String value) {
        if (status != null) status.setText(value);
    }

    private void addLine(String who, String message) {
        if (conversation != null) {
            conversation.append("\n" + who + "\n" + message + "\n");
        }
    }

    private void setSpeechLanguage() {
        if (tts == null || !ttsReady) return;
        Locale locale = language.equals("hi") ? new Locale("hi", "IN") : new Locale("en", "IN");
        int result = tts.setLanguage(locale);
        if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US);
        }
    }

    private void speak(String message) {
        if (ttsReady) {
            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "tuesday_reply");
        }
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("SPEECH RECOGNITION UNAVAILABLE");
            Toast.makeText(this, "Enable a speech recognition service.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                    language.equals("hi") ? "hi-IN" : "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                    language.equals("hi") ? "hi-IN" : "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                    language.equals("hi") ? "Tuesday सुन रही है…" : "Tuesday is listening…");
            isListening = true;
            setStatus("LISTENING…");
            micButton.setText("LISTENING…");
            startActivityForResult(intent, REQUEST_SPEECH);
        } catch (ActivityNotFoundException ex) {
            isListening = false;
            setStatus("NO SPEECH RECOGNIZER FOUND");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_SPEECH) return;
        isListening = false;
        micButton.setText("🎙   TALK TO TUESDAY");
        if (resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                String heard = matches.get(0);
                addLine("YOU", heard);
                handleCommand(heard);
                setStatus("READY • TAP TO TALK");
                return;
            }
        }
        setStatus("READY • I DIDN'T CATCH THAT");
    }

    private void sendTypedMessage() {
        if (messageInput == null) return;
        String message = messageInput.getText().toString().trim();
        if (message.isEmpty()) return;
        messageInput.setText("");
        addLine("YOU", message);
        handleCommand(message);
        setStatus("READY • MESSAGE PROCESSED");
    }

    private void handleCommand(String raw) {
        String text = raw.toLowerCase(Locale.ROOT);
        String reply;
        if (text.contains("time") || text.contains("समय") || text.contains("बजे")) {
            reply = "अभी समय है " +
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date());
        } else if (text.contains("date") || text.contains("तारीख") ||
                text.contains("दिनांक")) {
            reply = "आज " +
                    DateFormat.getDateInstance(DateFormat.LONG).format(new Date());
        } else if (text.contains("youtube")) {
            openWeb("https://www.youtube.com");
            reply = language.equals("hi") ? "YouTube खोल रही हूँ।" : "Opening YouTube.";
        } else if (text.contains("google")) {
            openWeb("https://www.google.com");
            reply = language.equals("hi") ? "Google खोल रही हूँ।" : "Opening Google.";
        } else if (text.startsWith("search ") || text.startsWith("सर्च ") ||
                text.contains("खोजो") || text.contains("search for")) {
            String query = raw.replaceFirst("(?i)^(search for|search|सर्च)", "").trim();
            if (query.isEmpty()) query = raw;
            openWeb("https://www.google.com/search?q=" + Uri.encode(query));
            reply = language.equals("hi") ? "इंटरनेट पर खोज रही हूँ।" : "Searching the web.";
        } else {
            openWeb("https://www.google.com/search?q=" + Uri.encode(raw));
            reply = language.equals("hi")
                    ? "इस सवाल का जवाब खोजने के लिए Google खोल रही हूँ।"
                    : "I don't have an AI answer engine yet, so I'm searching the web for this.";
        }
        addLine("TUESDAY", reply);
        speak(reply);
    }

    private void openWeb(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException ex) {
            Toast.makeText(this, "No browser app found.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MIC) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setStatus("READY • TAP TO TALK");
            } else {
                setStatus("MICROPHONE PERMISSION REQUIRED");
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
