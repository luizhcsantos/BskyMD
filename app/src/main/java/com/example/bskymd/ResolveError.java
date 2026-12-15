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
        switch(this) {
            case INVALID_URL:
                return "URL inválida";
            case NO_EMBED:
                return "Nenhum embed encontrado";
            case UNSUPPORTED_MEDIA:
                return "Mídia não suportada";
            case RECORD_NOT_FOUND:
                return "Registro não encontrado";
            case MAX_DEPTH_REACHED:
                return "Profundidade máxima atingida";
            case NETWORK_ERROR:
                return "Erro de rede";
            default:
                throw new IllegalStateException("Unexpected value: " + this);
        }
    }
}
