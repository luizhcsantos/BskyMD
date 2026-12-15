package com.example.bskymd;

public class VideoResult {

    // Objeto imutável que transporta os metadados
    // prontos para o DownloadManager.
    private String downloadUrl;
    private String fileName;
    private boolean isGif;

    public VideoResult() {
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public String getFileName() {
        return fileName;
    }

    public boolean isGif() {
        return isGif;
    }
}
