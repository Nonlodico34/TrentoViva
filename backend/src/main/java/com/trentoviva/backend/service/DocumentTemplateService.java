package com.trentoviva.backend.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.trentoviva.backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentTemplateService {

    private static final Pattern IF_BLOCK_PATTERN = Pattern.compile(
            "\\{\\{#if\\s+([a-zA-Z0-9_]+)\\}\\}(.*?)\\{\\{/if\\}\\}",
            Pattern.DOTALL
    );

    private final Path templatesDir;
    private final Map<String, CachedTemplate> cache = new ConcurrentHashMap<>();

    public DocumentTemplateService(
            @Value("${app.templates.dir:templates}") String templatesDirPath
    ) {
        this.templatesDir = Path.of(templatesDirPath);
    }

    public String renderTemplate(String relativePath, Map<String, String> variables) {
        String raw = loadTemplate(relativePath);
        String resolved = applyConditionals(raw, variables);
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            String rawVal = entry.getValue() != null ? entry.getValue() : "";
            resolved = resolved.replace("{{{" + entry.getKey() + "}}}", rawVal);
            resolved = resolved.replace("{{" + entry.getKey() + "}}", escapeXml(rawVal));
        }
        return resolved;
    }

    public byte[] renderPdfFromTemplate(String relativePath, Map<String, String> variables) {
        String xhtml = renderTemplate(relativePath, variables);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(xhtml, templatesDir.toUri().toString());
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF_GENERATION_FAILED",
                    "Failed to render PDF document: " + e.getMessage()
            );
        }
    }

    // Strip style/script blocks and format structural tags so plain text never leaks CSS.
    public String htmlToPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String cleaned = html
                .replaceAll("(?is)<style\\b[^>]*>.*?</style>", "")
                .replaceAll("(?is)<script\\b[^>]*>.*?</script>", "")
                .replaceAll("(?is)<head\\b[^>]*>.*?</head>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|h1|h2|h3|h4|tr|li|blockquote)>", "\n")
                .replaceAll("(?i)</(td|th)>", " ")
                .replaceAll("(?s)<[^>]+>", "");

        cleaned = unescapeBasicEntities(cleaned)
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" *\n *", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();

        return cleaned;
    }

    private String applyConditionals(String template, Map<String, String> variables) {
        Matcher matcher = IF_BLOCK_PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String body = matcher.group(2);
            String val = variables.get(key);
            boolean truthy = val != null && !val.isBlank() && !"false".equalsIgnoreCase(val);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(truthy ? body : ""));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String loadTemplate(String relativePath) {
        Path filePath = templatesDir.resolve(relativePath).normalize();
        if (!filePath.startsWith(templatesDir.normalize())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TEMPLATE_PATH", "Invalid template path");
        }

        if (Files.exists(filePath) && Files.isRegularFile(filePath)) {
            try {
                FileTime mtime = Files.getLastModifiedTime(filePath);
                CachedTemplate cached = cache.get(relativePath);
                if (cached != null && cached.lastModified().equals(mtime)) {
                    return cached.content();
                }
                String content = Files.readString(filePath, StandardCharsets.UTF_8);
                cache.put(relativePath, new CachedTemplate(content, mtime));
                return content;
            } catch (IOException e) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "TEMPLATE_READ_ERROR", "Unable to read template file: " + relativePath);
            }
        }

        String cpPath = "templates/" + relativePath.replace('\\', '/');
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(cpPath)) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
        }

        throw new ApiException(HttpStatus.NOT_FOUND, "TEMPLATE_NOT_FOUND", "Template file not found: " + relativePath);
    }

    private static String unescapeBasicEntities(String text) {
        return text
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    private static String escapeXml(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private record CachedTemplate(String content, FileTime lastModified) {}
}
