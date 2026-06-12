package com.karen.scraper;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class ProfileScraper {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Properties config;
    private final ImageDownloader imageDownloader = new ImageDownloader();

    public ProfileScraper(WebDriver driver, Properties config) {
        this.driver = driver;
        this.config = config;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    public void login(String username, String password) {
        String loginUrl = config.getProperty("login.url");
        driver.get(loginUrl);

        typeCss("selector.login.username", username);
        typeCss("selector.login.password", password);
        clickCss("selector.login.button");

        String successSelector = config.getProperty("selector.login.success.marker", "body");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(successSelector)));
    }

    public Perfil scrapeProfileHeader(String profileInput) {
        String profileUrl = profileUrl(profileInput);
        driver.get(profileUrl);
        waitForBody();
        pause();

        return new Perfil(
                profileInput,
                driver.getCurrentUrl(),
                textOrEmpty(config.getProperty("selector.profile.posts.count")),
                textOrEmpty(config.getProperty("selector.profile.followers.count")),
                textOrEmpty(config.getProperty("selector.profile.following.count")),
                Instant.now().toString()
        );
    }

    public List<String> collectPostLinks() {
        int maxPosts = Integer.parseInt(config.getProperty("max.posts.per.profile", "20"));
        String selector = config.getProperty("selector.profile.post.links");

        Set<String> links = new LinkedHashSet<>();
        long lastHeight = -1;

        while (links.size() < maxPosts) {
            List<WebElement> elements = driver.findElements(By.cssSelector(selector));

            for (WebElement element : elements) {
                String href = element.getAttribute("href");
                if (href != null && !href.isBlank()) {
                    links.add(href);
                }
                if (links.size() >= maxPosts) break;
            }

            ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            pause();

            long newHeight = ((Number) ((JavascriptExecutor) driver)
                    .executeScript("return document.body.scrollHeight")).longValue();

            if (newHeight == lastHeight) break;
            lastHeight = newHeight;
        }

        return links.stream().limit(maxPosts).collect(Collectors.toList());
    }

    public Post scrapePost(String profileInput, String postUrl, Path imageFolder) {
        driver.get(postUrl);
        waitForBody();
        pause();

        String caption = textOrEmpty(config.getProperty("selector.post.caption"));
        String likes = textOrEmpty(config.getProperty("selector.post.likes"));
        String comments = textOrEmpty(config.getProperty("selector.post.comments"));
        String date = dateOrText(config.getProperty("selector.post.date"));

        List<String> imageFiles = new ArrayList<>();
        String imageSelector = config.getProperty("selector.post.images");

        List<WebElement> images = driver.findElements(By.cssSelector(imageSelector));
        int index = 1;

        for (WebElement img : images) {
            String src = img.getAttribute("src");
            if (src == null || src.isBlank()) {
                src = img.getAttribute("currentSrc");
            }

            String postId = postUrl.replaceAll("/+$", "");
            postId = postId.substring(postId.lastIndexOf("/") + 1);

            String saved = imageDownloader.download(
                    src,
                    imageFolder.resolve(safeFolder(profileInput)),
                    postId + "_" + index
            );

            if (!saved.isBlank()) {
                imageFiles.add(saved);
                index++;
            }
        }

        return new Post(
                profileInput,
                driver.getCurrentUrl(),
                caption,
                likes,
                comments,
                date,
                imageFiles,
                Instant.now().toString()
        );
    }

    private String profileUrl(String profileInput) {
        if (profileInput.startsWith("http://") || profileInput.startsWith("https://")) {
            return profileInput;
        }

        return config.getProperty("profile.url.pattern").replace("{profile}", profileInput);
    }

    private void waitForBody() {
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("body")));
    }

    private void typeCss(String property, String value) {
        String selector = config.getProperty(property);
        WebElement element = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(selector)));
        element.clear();
        element.sendKeys(value);
    }

    private void clickCss(String property) {
        String selector = config.getProperty(property);
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(selector)));
        element.click();
    }

    private String textOrEmpty(String selector) {
        try {
            if (selector == null || selector.isBlank()) return "";
            return driver.findElement(By.cssSelector(selector)).getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private String dateOrText(String selector) {
        try {
            if (selector == null || selector.isBlank()) return "";
            WebElement el = driver.findElement(By.cssSelector(selector));
            String datetime = el.getAttribute("datetime");
            if (datetime != null && !datetime.isBlank()) return datetime;
            return el.getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private void pause() {
        try {
            int min = Integer.parseInt(config.getProperty("min.pause.ms", "1500"));
            int max = Integer.parseInt(config.getProperty("max.pause.ms", "3500"));
            int delay = min + new Random().nextInt(Math.max(1, max - min));
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String safeFolder(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
