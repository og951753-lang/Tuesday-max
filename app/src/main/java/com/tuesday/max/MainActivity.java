package com.tuesday.max;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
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
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String language = "hi";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
            setStatus("Ready. Tap the microphone to speak.");
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 24);
        root.setBackgroundColor(0xFF101827);

        TextView heading = new TextView(this);
        heading.setText("TUESDAY MAX");
        heading.setTextColor(0xFFFFFFFF);
        heading.setTextSize(28);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 20, 0, 8);
        root.addView(heading);

        TextView subtitle = new TextView(this);
        subtitle.setText("Your voice assistant");
        subtitle.setTextColor(0xFFB8C5D8);
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        status = new TextView(this);
        status.setText("Starting Tuesday MAX…");
        status.setTextColor(0xFF83D7C5);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 28, 0, 20);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        conversation = new TextView(this);
        conversation.setText("Tuesday: Hello! Tap the microphone and say something.\n");
        conversation.setTextColor(0xFFFFFFFF);
        conversation.setTextSize(17);
        conversation.setPadding(18, 18, 18, 18);
        conversation.setBackgroundColor(0xFF1C293B);
        scroll.addView(conversation);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollParams.setMargins(0, 12, 0, 16);
        root.addView(scroll, scrollParams);

        Button mic = makeButton("🎙  TALK TO TUESDAY");
        mic.setOnClickListener(v -> startListening());
        root.addView(mic);

        Button languageButton = makeButton("Language: हिन्दी");
        languageButton.setOnClickListener(v -> {
            language = language.equals("hi") ? "en" : "hi";
            languageButton.setText(language.equals("hi") ? "Language: हिन्दी" : "Language: English");
            setSpeechLanguage();
            addLine("System", language.equals("hi") ? "भाषा हिन्दी चुनी गई।" : "English selected.");
        });
        LinearLayout.LayoutParams langParams = new LinearLayout.LayoutParams(-1, -2);
        langParams.topMargin = 10;
        root.addView(languageButton, langParams);
        setContentView(root);
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(16);
        return button;
    }

    private void setStatus(String value) {
        if (status != null) status.setText(value);
    }

    private void addLine(String who, String message) {
        conversation.append("\n" + who + ": " + message + "\n");
    }

    private void setSpeechLanguage() {
        if (tts == null || !ttsReady) return;
        Locale locale = language.equals("hi") ? new Locale("hi", "IN") : Locale.US;
        int result = tts.setLanguage(locale);
        if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US);
        }
    }

    private void speak(String message) {
        if (ttsReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "tuesday_reply");
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("Speech recognition is not available on this phone.");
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
            startActivityForResult(intent, REQUEST_SPEECH);
            setStatus("Listening…");
        } catch (ActivityNotFoundException ex) {
            setStatus("No compatible speech recognition app was found.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_SPEECH) return;
        if (resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                String heard = matches.get(0);
                addLine("You", heard);
                handleCommand(heard);
                setStatus("Ready.");
                return;
            }
        }
        setStatus("I didn't catch that. Tap the microphone and try again.");
    }

    private void handleCommand(String raw) {
        String text = raw.toLowerCase(Locale.ROOT);
        String reply;
        if (text.contains("time") || text.contains("समय") || text.contains("बजे")) {
            reply = "अभी समय है " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date());
        } else if (text.contains("date") || text.contains("तारीख") || text.contains("दिनांक")) {
            reply = "आज " + DateFormat.getDateInstance(DateFormat.LONG).format(new Date());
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
            reply = language.equals("hi")
                    ? "मैंने सुना: " + raw + "। अभी मेरी शुरुआती build में सीमित commands हैं।"
                    : "I heard: " + raw + ". My starter build currently supports limited commands.";
        }
        addLine("Tuesday", reply);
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
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MIC) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setStatus("Microphone permission granted. Tap to speak.");
            } else {
                setStatus("Microphone permission is needed for voice input.");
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
