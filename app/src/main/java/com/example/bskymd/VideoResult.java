package com.example.bskymd;

public class VideoResult {

    // Objeto imutável que transporta os metadados
    // prontos para o DownloadManager.
    private final String downloadUrl;
    private final String fileName;
    private final boolean isGif;

    public VideoResult(String externalUri, String fileNAme, boolean b) {
        this.downloadUrl = externalUri;
        this.fileName = fileNAme;
        this.isGif = b;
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
