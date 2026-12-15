package com.example.bskymd;

public interface VideoResolveCallback {

    // Contrato de comunicação assíncrona entre
    // o BlueskyVideoResolver e a MainActivity.

    // Notifica que a URL final do .mp4 está pronta para download.
    void onSuccess(VideoResult result);

    // Notifica qualquer falha de validação, rede ou
    // ausência de vídeo no post.
    void onError(ResolveError erro);
}
