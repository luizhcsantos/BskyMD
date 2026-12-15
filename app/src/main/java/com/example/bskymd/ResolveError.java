package com.example.bskymd;

public enum ResolveError {

    INVALID_URL, NO_EMBED,
    UNSUPPORTED_MEDIA,
    RECORD_NOT_FOUND,
    MAX_DEPTH_REACHED,
    NETWORK_ERROR;


    // Retorna a mensagem correspondente
    // ao erro para ser exibida diretamente
    // no TextView da tela.
    public String getUserMessage() {
        return null;
    }
}
