package com.example.bskymd;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Arrays;
import java.util.Objects;

public class MainActivity extends AppCompatActivity implements VideoResolveCallback {

    private EditText editTextLinkPost;
    private Button button_download;
    private TextView text_view_ph;
    private ProgressBar progressBar;

    private static final String TAG = "MyActivity";


    private BlueskyVideoResolver resolver = new BlueskyVideoResolver();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        editTextLinkPost = findViewById(R.id.editTextLinkPost);
        button_download = findViewById(R.id.button_download);
        text_view_ph = findViewById(R.id.textViewLink);
        progressBar = findViewById(R.id.progressBar);

        handleIncomingIntent(getIntent());

        button_download.setOnClickListener(v -> {

            String link = editTextLinkPost.getText().toString().trim();

            if (link.isEmpty()) {
                Toast.makeText(
                        MainActivity.this,
                        "Link não pode ser vazio",
                        Toast.LENGTH_LONG
                ).show();
            }
            else {
                startDownloadFlow(link);
            }

        });

        if (savedInstanceState == null) {
            handleIncomingIntent(getIntent());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }


    // Verifica se a ação é Intent.ACTION_SEND (text/plain),
    // preenche o EditText com Intent.EXTRA_TEXT e inicia o fluxo.
    private void handleIncomingIntent(Intent intent) {

        Log.d("BSKY_INTENT", "Action: " + intent.getAction()
                + " | Type: " + intent.getType()
                + " | Extras: " + intent.getExtras());

        if (Intent.ACTION_SEND.equals(intent.getAction()) && intent.getType() != null && intent.getType().startsWith("text/")) {
            String rawInput = intent.getStringExtra(Intent.EXTRA_TEXT);
            Log.i(TAG, "teste");
            if (rawInput != null) {
                editTextLinkPost.setText(intent.getStringExtra(Intent.EXTRA_TEXT));
                startDownloadFlow(rawInput);
            }

        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        resolver.shutdown();
    }


    // Chama PostUrlParser.parse(rawInput), ativa o estado
    // de carregamento e invoca resolver.resolveAsync(...),
    // garantindo que os callbacks atualizem a tela via runOnUiThread(...).
    private void startDownloadFlow(String rawInput) {
        PostUrlParser.ParsedPost parsed = PostUrlParser.parse(rawInput);
        if (parsed != null) {
            text_view_ph.setText("actor: "+parsed.getActor() + "|| rkey: "+parsed.getRkey());
            return;
        }
        setLoadingState(true, "Resolvendo...");
        resolver.resolveAsync(parsed.getActor(), parsed.getRkey(), this);

    }


    // Controla setEnabled(!isLoading) no botão, alterna
    // View.VISIBLE / View.GONE no ProgressBar e atualiza o TextView.
    private void setLoadingState(boolean isLoading, String statusMessage) {
        button_download.setEnabled(!isLoading);
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        text_view_ph.setText(statusMessage);
    }


    // Cria o DownloadManager.Request com MIME type
    // video/mp4, destino em Environment.DIRECTORY_MOVIES e
    // enfileira no DownloadManager nativo.
    private void enqueueDownload(VideoResult result) {
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(result.getDownloadUrl()));
        request.setTitle(result.getFileName());
        request.setDescription("Baixando vídeo do Bluesky");
        request.setMimeType("video/mp4");
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_MOVIES,
                "Bluesky/" + result.getFileName()
        );

        DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (downloadManager != null) {
            downloadManager.enqueue(request);
        }
    }

    @Override
    public void onSuccess(VideoResult result) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Log.w(TAG, "Activity já finalizada, ignorando callback onSuccess.");
                setLoadingState(false, "Download iniciado...");
                enqueueDownload(result);
            }
        });
    }

    @Override
    public void onError(ResolveError erro) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            setLoadingState(false, "Erro: " + erro.getUserMessage());
        });
    }


}
