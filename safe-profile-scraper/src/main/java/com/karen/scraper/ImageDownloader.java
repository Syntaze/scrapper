package com.karen.scraper;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;

public class ImageDownloader {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public String download(String imageUrl, Path destinationFolder, String baseName) {
        try {
            if (imageUrl == null || imageUrl.isBlank() || imageUrl.startsWith("data:")) {
                return "";
            }

            Files.createDirectories(destinationFolder);

            String extension = guessExtension(imageUrl);
            Path destination = destinationFolder.resolve(safeFileName(baseName) + extension);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(imageUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                Files.write(destination, response.body());
                return destination.toString();
            }

            System.out.println("Não consegui baixar imagem: HTTP " + response.statusCode() + " - " + imageUrl);
            return "";
        } catch (Exception e) {
            System.out.println("Erro ao baixar imagem: " + imageUrl + " | " + e.getMessage());
            return "";
        }
    }

    private static String guessExtension(String url) {
        String clean = url.split("\\?")[0].toLowerCase();
        if (clean.endsWith(".png")) return ".png";
        if (clean.endsWith(".webp")) return ".webp";
        if (clean.endsWith(".jpeg")) return ".jpeg";
        return ".jpg";
    }

    private static String safeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
