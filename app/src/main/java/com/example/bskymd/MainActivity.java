package com.example.bskymd;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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

    private static final String TAG = "MyActivity";


    private BlueskyVideoResolver resolver = new BlueskyVideoResolver();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        editTextLinkPost = findViewById(R.id.editTextLinkPost);
        button_download = findViewById(R.id.button_download);
        text_view_ph = findViewById(R.id.textViewLink);


        handleIncomingIntent(getIntent());

        button_download.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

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

            }
        });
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
        PostUrlParser.ParsedPost parse = PostUrlParser.parse(rawInput);
        if (parse != null) {
            text_view_ph.setText("actor: "+parse.getActor() + "|| rkey: "+parse.getRkey());
            setLoadingState(true, "Resolvendo...");
            resolver.resolveAsync(parse.getActor(), parse.getRkey(), this);
        }

    }


    // Controla setEnabled(!isLoading) no botão, alterna
    // View.VISIBLE / View.GONE no ProgressBar e atualiza o TextView.
    private void setLoadingState(boolean isLoading, String statusMessage) {

    }


    // Cria o DownloadManager.Request com MIME type
    // video/mp4, destino em Environment.DIRECTORY_MOVIES e
    // enfileira no DownloadManager nativo.
    private void enqueueDownload(VideoResult result) {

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
