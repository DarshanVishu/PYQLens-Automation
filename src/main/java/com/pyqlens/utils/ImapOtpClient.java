package com.pyqlens.utils;

import com.pyqlens.config.ConfigManager;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.UIDFolder;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ImapOtpClient {

    private static final Pattern SIX_DIGIT_OTP = Pattern.compile("\\b(\\d{6})\\b");
    private static final Pattern SPACED_SIX_DIGIT_OTP =
            Pattern.compile("\\b(\\d)\\s+(\\d)\\s+(\\d)\\s+(\\d)\\s+(\\d)\\s+(\\d)\\b");

    private final String host;
    private final int port;
    private final boolean ssl;
    private final String username;
    private final String password;
    private final long pollIntervalMs;

    public ImapOtpClient() {
        this(
                ConfigManager.get("mail.imap.host", "imap.hostinger.com"),
                parsePort(ConfigManager.get("mail.imap.port", "993")),
                Boolean.parseBoolean(ConfigManager.get("mail.imap.ssl", "true")),
                resolveCredential("mail.imap.username", "PYQLENS_IMAP_USERNAME"),
                resolveCredential("mail.imap.password", "PYQLENS_IMAP_PASSWORD"),
                parsePollInterval(ConfigManager.get("mail.imap.pollIntervalMs", "2000"))
        );
    }

    public ImapOtpClient(
            String host,
            int port,
            boolean ssl,
            String username,
            String password,
            long pollIntervalMs) {
        this.host = host;
        this.port = port;
        this.ssl = ssl;
        this.username = username != null ? username.trim() : "";
        this.password = password != null ? password.trim() : "";
        this.pollIntervalMs = Math.max(500L, pollIntervalMs);
    }

    /**
     * Call this RIGHT BEFORE clicking the button that triggers the OTP email.
     */
    public Map<String, Long> snapshotLatestUids() {
        validateCredentials();
        Map<String, Long> maxUids = new HashMap<>();
        Properties props = buildMailProperties();

        try {
            Session session = Session.getInstance(props);
            String protocol = ssl ? "imaps" : "imap";
            try (Store store = session.getStore(protocol)) {
                store.connect(host, port, username, password);

                for (String folderName : candidateFolders()) {
                    Folder folder = store.getFolder(folderName);
                    if (folder == null || !folder.exists()) {
                        continue;
                    }
                    folder.open(Folder.READ_ONLY);
                    try {
                        long maxUid = 0L;
                        if (folder instanceof UIDFolder uidFolder && folder.getMessageCount() > 0) {
                            Message latest = folder.getMessage(folder.getMessageCount());
                            maxUid = uidFolder.getUID(latest);
                        }
                        maxUids.put(folderName, maxUid);
                    } finally {
                        folder.close(false);
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to snapshot IMAP folder UIDs before OTP request", e);
        }

        return maxUids;
    }

    /**
     * Call this RIGHT AFTER clicking the button that triggers the OTP email.
     */
    @SuppressWarnings("BusyWait")
    public String waitForNewOtp(Map<String, Long> baselineUids, long timeoutMs) {
        validateCredentials();
        long deadline = System.currentTimeMillis() + Math.max(1000L, timeoutMs);
        Properties props = buildMailProperties();
        Exception lastError = null;

        while (System.currentTimeMillis() < deadline) {
            try {
                Session session = Session.getInstance(props);
                String protocol = ssl ? "imaps" : "imap";
                try (Store store = session.getStore(protocol)) {
                    store.connect(host, port, username, password);

                    for (String folderName : candidateFolders()) {
                        Folder folder = store.getFolder(folderName);
                        if (folder == null || !folder.exists() || !(folder instanceof UIDFolder uidFolder)) {
                            continue;
                        }

                        long previousMaxUid = baselineUids.getOrDefault(folderName, 0L);
                        folder.open(Folder.READ_WRITE);
                        try {
                            Message[] newMessages = uidFolder.getMessagesByUID(previousMaxUid + 1, UIDFolder.LASTUID);
                            for (int i = newMessages.length - 1; i >= 0; i--) {
                                Message msg = newMessages[i];
                                if (msg.isExpunged()) {
                                    continue;
                                }
                                long uid = uidFolder.getUID(msg);
                                if (uid <= previousMaxUid || !isPyqlensOtpEmail(msg)) {
                                    continue;
                                }

                                String code = extractOtpCode(extractMessageText(msg));
                                if (code != null) {
                                    msg.setFlag(Flags.Flag.SEEN, true);
                                    return code;
                                }
                            }
                        } finally {
                            folder.close(false);
                        }
                    }
                }
            } catch (Exception ex) {
                lastError = ex;
            }

            try {
                Thread.sleep(pollIntervalMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while polling Hostinger IMAP for OTP", ie);
            }
        }

        String details = lastError != null ? " Last IMAP error: " + lastError.getMessage() : "";
        throw new IllegalStateException(
                "Timed out waiting for a new PYQLens OTP email for '" + username + "' in INBOX / INBOX.Junk." + details,
                lastError);
    }

    private static String resolveCredential(String configKey, String fallbackEnvKey) {
        String fromConfig = ConfigManager.get(configKey, "");
        if (fromConfig != null && !fromConfig.isBlank()) {
            return fromConfig.trim();
        }
        String fromFallbackEnv = System.getenv(fallbackEnvKey);
        return fromFallbackEnv != null ? fromFallbackEnv.trim() : "";
    }

    private static int parsePort(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return 993;
        }
    }

    private static long parsePollInterval(String raw) {
        try {
            return Long.parseLong(raw.trim());
        } catch (Exception e) {
            return 2000L;
        }
    }

    private Set<String> candidateFolders() {
        Set<String> folders = new LinkedHashSet<>();
        String configured = ConfigManager.get("mail.imap.folder", "INBOX");
        if (configured != null && !configured.isBlank()) {
            folders.add(configured.trim());
        }
        folders.add("INBOX");
        folders.add("INBOX.Junk");
        folders.add("Junk");
        folders.add("Spam");
        return folders;
    }

    private boolean isPyqlensOtpEmail(Message msg) {
        try {
            String from = formatFromAddresses(msg.getFrom()).toLowerCase();
            String subject = msg.getSubject() != null ? msg.getSubject().toLowerCase() : "";
            return from.contains("pyqlens.rankbook.cloud")
                    || from.contains("pyqlens")
                    || from.contains("rankbook")
                    || subject.contains("pyqlens")
                    || subject.contains("sign-in code")
                    || subject.contains("sign-up code")
                    || subject.contains("otp");
        } catch (Exception e) {
            return false;
        }
    }

    private String extractOtpCode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher direct = SIX_DIGIT_OTP.matcher(text);
        if (direct.find()) {
            return direct.group(1);
        }
        Matcher spaced = SPACED_SIX_DIGIT_OTP.matcher(text);
        if (spaced.find()) {
            return spaced.group(1) + spaced.group(2) + spaced.group(3)
                    + spaced.group(4) + spaced.group(5) + spaced.group(6);
        }
        return null;
    }

    private void validateCredentials() {
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "Set IMAP credentials via -Dmail.imap.username / -Dmail.imap.password or env vars "
                            + "MAIL_IMAP_USERNAME / MAIL_IMAP_PASSWORD (or PYQLENS_IMAP_USERNAME / PYQLENS_IMAP_PASSWORD).");
        }
    }

    private Properties buildMailProperties() {
        Properties props = new Properties();
        String prefix = ssl ? "mail.imaps" : "mail.imap";
        props.put("mail.store.protocol", ssl ? "imaps" : "imap");
        props.put(prefix + ".host", host);
        props.put(prefix + ".port", String.valueOf(port));
        props.put(prefix + ".connectiontimeout", "10000");
        props.put(prefix + ".timeout", "10000");
        if (ssl) {
            props.put("mail.imaps.ssl.enable", "true");
            props.put("mail.imaps.ssl.trust", host);
        }
        return props;
    }

    private String formatFromAddresses(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Address addr : addresses) {
            if (addr != null) {
                if (!sb.isEmpty()) {
                    sb.append(", ");
                }
                sb.append(addr);
            }
        }
        return sb.toString();
    }

    private String extractMessageText(Message msg) {
        StringBuilder sb = new StringBuilder();
        try {
            appendPartText(msg.getContent(), sb);
        } catch (Exception ignored) {
            // Fall back to whatever text was extracted before a malformed MIME part
        }
        return sb.toString();
    }

    private void appendPartText(Object content, StringBuilder out) {
        if (content == null) {
            return;
        }
        switch (content) {
            case String text -> {
                String stripped = text
                        .replaceAll("(?is)<style.*?>.*?</style>", " ")
                        .replaceAll("(?is)<script.*?>.*?</script>", " ")
                        .replaceAll("<[^>]+>", " ")
                        .replace("&nbsp;", " ");
                out.append(stripped).append('\n');
            }
            case Multipart multipart -> {
                try {
                    for (int i = 0; i < multipart.getCount(); i++) {
                        BodyPart part = multipart.getBodyPart(i);
                        appendPartText(part.getContent(), out);
                    }
                } catch (Exception ignored) {
                    // Skip unreadable MIME sub-parts
                }
            }
            case BodyPart bodyPart -> {
                try {
                    appendPartText(bodyPart.getContent(), out);
                } catch (Exception ignored) {
                    // Skip unreadable body part
                }
            }
            default -> { }
        }
    }
}