package com.example.bskymd;

import android.text.style.EasyEditSpan;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

public class BlueskyVideoResolver {
    // Encapsula o ExecutorService, toda a comunicação HTTP e a
    // navegação recursiva no JSON do protocolo AT.
    private boolean isGif;
    private final ExecutorService executor;

    public BlueskyVideoResolver() {
        this.executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    }

    // Submete a tarefa ao ExecutorService interno, captura
    // exceções e dispara onSuccess ou onError no callback.
    public void resolveAsync(String actor, String rkey, VideoResolveCallback callback) {
        String did = actor;
        String cid = rkey;

        if (callback == null) return;
        executor.execute(() -> {
            try {
                VideoResult result = resolveInternal(did, cid, 0);
                callback.onSuccess(result);
            }
            catch(ResolveException e) {
                callback.onError(e.getError());
            }
            catch(Exception e) {
                callback.onError(ResolveError.NETWORK_ERROR);
            }

        });

    }

    // Chama shutdownNow() no ExecutorService para liberar
    // threads quando a Activity for encerrada.
    public void shutdown() {
        executor.shutdownNow();
    }


    // Coordena o fluxo completo dentro da thread de
    // trabalho e controla a profundidade máxima de citações.
    private VideoResult resolveInternal(String actor, String rkey, int depth) throws ResolveException {

        String did = actor;
        if (depth > 2) {
            throw new ResolveException(ResolveError.MAX_DEPTH_REACHED);
        }

        if (!actor.startsWith("did:")) {
            did = resolveHandleToDid(actor);
            if (did == null || did.isEmpty()) {
                throw new ResolveException(ResolveError.RECORD_NOT_FOUND);
            }
        }
        JSONObject postRecord = fetchPostRecord(did, rkey);
        if (postRecord == null) {
            throw new ResolveException(ResolveError.RECORD_NOT_FOUND);
        }

        JSONObject value = postRecord.optJSONObject("value");
        if (value == null) {
            throw new ResolveException(ResolveError.RECORD_NOT_FOUND);
        }

        JSONObject embed = value.optJSONObject("embed");
        if (embed == null) {
            throw new ResolveException(ResolveError.NO_EMBED);
        }

        return parseEmbed(did, embed, depth);

    }

    // Se actor não começar com "did:", consulta
    // com.atproto.identity.resolveHandle e extrai o "did".
    private String resolveHandleToDid(String handle) {
        try {
            String encodedHandle = URLEncoder.encode(handle, "UTF-8");
            String url = "https://public.api.bsky.app/xrpc/com.atproto.identity.resolveHandle?handle=" + encodedHandle;
            JSONObject json = httpGetJson(url);
            if (json == null) {
                return null;
            }
            String resolveDid = json.optString("did", null);
            return resolveDid.isEmpty() ? null : resolveDid;
        } catch (Exception e) {
            return null;
        }
    }


    // Consulta com.atproto.repo.getRecord e retorna o
    // JSONObject do registro (ou null se o status HTTP não for 200).
    private JSONObject fetchPostRecord(String did, String rkey) {
        try {
            String encodedDid = URLEncoder.encode(did, StandardCharsets.UTF_8);
            String encodedRkey = URLEncoder.encode(rkey, StandardCharsets.UTF_8);
            String url = "https://public.api.bsky.app/xrpc/com.atproto.repo.getRecord"
                    + "?repo=" + encodedDid
                    + "&collection=app.bsky.feed.post"
                    + "&rkey=" + encodedRkey;
            JSONObject json = httpGetJson(url);
            return json;
        } catch (Exception e) {
            return null;
        }
    }

    // Avalia embed.optString("$type"):
    //Em app.bsky.embed.video, extrai o cid e a flag presentation == "gif".
    //Em app.bsky.embed.record e recordWithMedia, extrai a at:// URI do post citado e chama
    // resolveInternal recursivamente (depth + 1).
    //Em app.bsky.embed.external, verifica se external.uri aponta para um .mp4/.gif do Tenor.
    private VideoResult parseEmbed(String authorDid, JSONObject embed, int depth) throws ResolveException{
        String type = embed.optString("$type");

        switch(type) {
            case "app.bsky.embed.video":
                return extractBlobVideo(authorDid, embed);

            case "app.bsky.embed.record": {
                JSONObject record = embed.optJSONObject("record");
                String uri = (record != null) ? record.optString("uri", "") : "";
                return followAtUri(uri, depth);
            }

            case "app.bsky.embed.recordWithMedia": {
                JSONObject media = embed.optJSONObject("media");
                if (media != null && "app.bsky.embed.video".equals(media.optString("$type"))) {
                    return extractBlobVideo(authorDid, media);
                }

                JSONObject outerRecord = embed.optJSONObject("record");
                JSONObject innerRecord = (outerRecord != null) ? outerRecord.optJSONObject("record") : null;
                String quotedUri = (innerRecord != null) ? innerRecord.optString("uri", "") : "";
                return followAtUri(quotedUri, depth);
            }

            case "app.bsky.embed.external": {
                JSONObject external = embed.optJSONObject("external");
                String externalUri = (external != null) ? external.optString("uri", "") : "";
                String cleanPath = externalUri.split("\\?")[0].toLowerCase(Locale.ROOT);

                if (cleanPath.endsWith(".mp4") || cleanPath.endsWith(".gif")) {
                    String fileNAme = "bsky_gif_" + System.currentTimeMillis() + ".mp4";
                    return new VideoResult(externalUri, fileNAme, true);
                }
                throw new ResolveException(ResolveError.UNSUPPORTED_MEDIA);

            }

            default:
                throw new ResolveException(ResolveError.UNSUPPORTED_MEDIA);
        }
    }

    private VideoResult followAtUri(String atUri, int depth) throws ResolveException {
        if (atUri == null || !atUri.startsWith("at://")) {
            throw new ResolveException(ResolveError.UNSUPPORTED_MEDIA);
        }

        // Exemplo de URI: at://did:plc:abc123xyz/app.bsky.feed.post/3l3vgf77uco2g
        String[] parts = atUri.substring("at://".length()).split("/");
        if (parts.length < 3 || !"app.bsky.feed.post".equals(parts[1])) {
            throw new ResolveException(ResolveError.UNSUPPORTED_MEDIA);
        }

        String quotedDid = parts[0];
        String quotedRkey = parts[2];

        return resolveInternal(quotedDid, quotedRkey, depth + 1);
    }

    private VideoResult extractBlobVideo(String did, JSONObject videoEmbed) throws ResolveException {
        JSONObject video = videoEmbed.optJSONObject("video");
        JSONObject ref = (video != null) ? video.optJSONObject("ref") : null;
        String cid = (ref != null) ? ref.optString("$link", "") : "";

        if (cid.isEmpty()) {
            throw new ResolveException(ResolveError.RECORD_NOT_FOUND);
        }

        boolean isGif = "gif".equals(videoEmbed.optString("presentation"));
        String pdsEndpoint = resolvePdsEndpoint(did);
        if (pdsEndpoint == null || pdsEndpoint.isEmpty()) {
            throw new ResolveException(ResolveError.NETWORK_ERROR);
        }

        String downloadUrl = buildBlobURl(pdsEndpoint, did, cid);
        String prefix = isGif ? "bsky_gif_" : "bsky_video_";
        String fileName = prefix + cid + ".mp4";

        return new VideoResult(downloadUrl, fileName, isGif);
    }


    // Consulta [https://plc.directory/](https://plc.directory/){did}
    // (ou .well-known/did.json para did:web:) e lê o serviceEndpoint
    // do PDS do dono real do vídeo.
    private String resolvePdsEndpoint(String did) {
        String docUrl;
        if (did.startsWith("did:plc:")) {
            docUrl = "https://plc.directory/" + did;
        } else if (did.startsWith("did:web:")) {
            String domain = did.substring("did:web:".length()).replace("%3A", ":");
            docUrl = "https://" + domain + "/.well-known/did.json";
        } else {
            return null;
        }

        JSONObject didDoc = httpGetJson(docUrl);
        if (didDoc == null) {
            return null;
        }

        JSONArray services = didDoc.optJSONArray("service");
        if (services == null) {
            return null;
        }

        for (int i = 0; i < services.length(); i++) {
            JSONObject service = services.optJSONObject(i);
            if (service == null) continue;

            String id = service.optString("id");
            String type = service.optString("type");
            if ("#atproto_pds".equals(id) || "AtprotoPersonalDataServer".equals(type)) {
                String endpoint = service.optString("serviceEndpoint", "");
                if (!endpoint.isEmpty()) {
                    return endpoint.endsWith("/")
                            ? endpoint.substring(0, endpoint.length() - 1)
                            : endpoint;
                }
            }
        }

        return null;
    }


    // Monta a URL completa de com.atproto.sync.getBlob.
    private String buildBlobURl(String pdsEndpoint, String did, String cid) {
        try {
            String encodedDid = URLEncoder.encode(did, StandardCharsets.UTF_8);
            String encodedCid = URLEncoder.encode(cid, StandardCharsets.UTF_8);
            return pdsEndpoint + "/xrpc/com.atproto.sync.getBlob?did=" + encodedDid + "&cid=" + encodedCid;
        } catch (Exception e) {
            return pdsEndpoint + "/xrpc/com.atproto.sync.getBlob?did=" + did + "&cid=" + cid;
        }
    }


    // Abre a HttpURLConnection, configura timeouts, valida
    // o código HTTP e converte o stream de resposta em JSONObject.
    private JSONObject httpGetJson(String urlString) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/json");

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
            return new JSONObject(response.toString());
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }


    private static class ResolveException extends Exception {
        private final ResolveError error;

        ResolveException(ResolveError error) {
            this.error = error;
        }

        ResolveError getError() {
            return error;
        }
    }


}
