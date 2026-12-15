package com.example.bskymd;

import android.util.Log;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PostUrlParser {


    private static final Pattern BSKY_POST_PATTERN = Pattern.compile(
            "(?:^|\\s|https?://)(?:www\\.)?bsky\\.app/profile/([^/?#\\s]+)/post/([a-zA-Z0-9]+)",
            Pattern.CASE_INSENSITIVE
    );

    public PostUrlParser() {
    }



    // Recebe o texto bruto do usuário, aplica o Pattern para
    // localizar bsky.app/profile/{actor}/post/{rkey} e retorna
    // um ParsedPost (ou null se o link for inválido).
    public static ParsedPost parse(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return null;
        }

        Matcher matcher = BSKY_POST_PATTERN.matcher(rawText.trim());
        if (!matcher.find())
            return null;

        String rawActor = matcher.group(1);
        String rkey = matcher.group(2);

        if (rawText == null || rkey == null)
            return null;

        // https://bsky.app/profile/artpopplio.bsky.social/post/3n4lredx32c2t
        String cleanActor = rawActor.startsWith("@") ? rawActor.substring(1) : rawActor;
        String notmalizedActor = cleanActor.toLowerCase(Locale.ROOT);

        if (notmalizedActor.isEmpty())
            return null;


        return new ParsedPost(notmalizedActor, rkey);
    }

    static class ParsedPost {

        private final String actor;
        private final String rkey;

        public ParsedPost(String actor, String rkey) {
            this.actor = actor;
            this.rkey = rkey;
        }

        public String getActor() {
            return actor;
        }

        public String getRkey() {
            return rkey;
        }
    }

}


