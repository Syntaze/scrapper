package com.karen.scraper;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Properties config = loadConfig();

        Path outputDir = Paths.get("output");
        Path imagesDir = outputDir.resolve("images");

        CsvWriter profilesCsv = new CsvWriter(
                outputDir.resolve("profiles.csv"),
                "profile_input", "profile_url", "posts_count", "followers_count", "following_count", "scraped_at"
        );

        CsvWriter postsCsv = new CsvWriter(
                outputDir.resolve("posts.csv"),
                "profile_input", "post_url", "caption", "likes", "comments", "date", "image_files", "scraped_at"
        );

        List<String> profiles = readProfiles(Paths.get("profiles.txt"));
        if (profiles.isEmpty()) {
            System.out.println("Coloque pelo menos 1 perfil no arquivo profiles.txt");
            return;
        }

        String username = getSecret("SCRAPER_USER", "Usuário/login");
        String password = getSecret("SCRAPER_PASS", "Senha");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications");

        WebDriver driver = new ChromeDriver(options);

        try {
            ProfileScraper scraper = new ProfileScraper(driver, config);

            System.out.println("Fazendo login...");
            scraper.login(username, password);

            for (String profile : profiles) {
                System.out.println("Coletando perfil: " + profile);

                Perfil profileData = scraper.scrapeProfileHeader(profile);

                profilesCsv.writeLine(List.of(
                        profileData.profileInput(),
                        profileData.profileUrl(),
                        profileData.postsCount(),
                        profileData.followersCount(),
                        profileData.followingCount(),
                        profileData.scrapedAt()
                ));

                List<String> postLinks = scraper.collectPostLinks();
                System.out.println("Posts encontrados: " + postLinks.size());

                for (String postUrl : postLinks) {
                    System.out.println("  Post: " + postUrl);

                    Post post = scraper.scrapePost(profile, postUrl, imagesDir);

                    postsCsv.writeLine(List.of(
                            post.profileInput(),
                            post.postUrl(),
                            post.caption(),
                            post.likes(),
                            post.comments(),
                            post.date(),
                            String.join(" | ", post.imageFiles()),
                            post.scrapedAt()
                    ));
                }
            }

            System.out.println("Finalizado. Veja a pasta output.");
        } finally {
            driver.quit();
        }
    }

    private static Properties loadConfig() throws IOException {
        Properties props = new Properties();

        try (InputStream input = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new FileNotFoundException("Não achei src/main/resources/config.properties");
            }
            props.load(input);
        }

        return props;
    }

    private static List<String> readProfiles(Path file) throws IOException {
        if (!Files.exists(file)) {
            Files.writeString(file, "# coloque um perfil por linha\n", StandardCharsets.UTF_8);
        }

        List<String> result = new ArrayList<>();

        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String clean = line.trim();
            if (!clean.isBlank() && !clean.startsWith("#")) {
                result.add(clean);
            }
        }

        return result;
    }

    private static String getSecret(String envName, String label) {
        String value = System.getenv(envName);
        if (value != null && !value.isBlank()) {
            return value;
        }

        Console console = System.console();
        if (console != null) {
            if (envName.toLowerCase().contains("pass")) {
                char[] pass = console.readPassword(label + ": ");
                return new String(pass);
            }
            return console.readLine(label + ": ");
        }

        System.out.print(label + ": ");
        Scanner scanner = new Scanner(System.in);
        return scanner.nextLine();
    }
}
