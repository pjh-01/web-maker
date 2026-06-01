package com.pjh.webmaker.util;

import cn.hutool.core.img.ImgUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.UUID;

@Slf4j
public class WebScreenshotUtils {

    private static WebDriver initChromeDriver(int width, int height) {
        try {
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--headless");
            options.addArguments("--disable-gpu");
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
            options.addArguments(String.format("--window-size=%d,%d", width, height));
            options.addArguments("--disable-extensions");
            options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
            WebDriver driver = new ChromeDriver(options);
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            return driver;
        } catch (Exception e) {
            log.error("鍒濆鍖?Chrome 娴忚鍣ㄥけ璐?, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "鍒濆鍖?Chrome 娴忚鍣ㄥけ璐?);
        }
    }

    public static String saveWebPageScreenshot(String webUrl) {
        if (StrUtil.isBlank(webUrl)) {
            log.error("缃戦〉URL涓嶈兘涓虹┖");
            return null;
        }
        final int defaultWidth = 1600;
        final int defaultHeight = 900;
        WebDriver webDriver = null;
        try {
            webDriver = initChromeDriver(defaultWidth, defaultHeight);
            String relativePath = UUID.randomUUID().toString().substring(0, 8);
            String rootPath = AppConstant.SCREEN_SHOT_ROOT_DIR + "/" + relativePath;
            FileUtil.mkdir(rootPath);

            final String imageSuffix = ".png";
            String imageSavePath = rootPath + "/" + RandomUtil.randomNumbers(5) + imageSuffix;
            webDriver.get(webUrl);
            waitForPageLoad(webDriver);

            byte[] screenshotBytes = ((TakesScreenshot) webDriver).getScreenshotAs(OutputType.BYTES);
            saveImage(screenshotBytes, imageSavePath);
            log.info("鍘熷鎴浘淇濆瓨鎴愬姛: {}", imageSavePath);

            final String compressionSuffix = "_compressed.jpg";
            String compressedImageName = RandomUtil.randomNumbers(5) + compressionSuffix;
            String compressedImagePath = rootPath + "/" + compressedImageName;
            compressImage(imageSavePath, compressedImagePath);
            log.info("鍘嬬缉鍥剧墖淇濆瓨鎴愬姛: {}", compressedImagePath);

            FileUtil.del(imageSavePath);
            return relativePath + "/" + compressedImageName;
        } catch (Exception e) {
            log.error("缃戦〉鎴浘澶辫触: {}", webUrl, e);
            return null;
        } finally {
            if (webDriver != null) {
                try {
                    webDriver.quit();
                } catch (Exception e) {
                    log.warn("鍏抽棴 Chrome 娴忚鍣ㄥけ璐? webUrl={}", webUrl, e);
                }
            }
        }
    }

    private static void saveImage(byte[] imageData, String imagePath) {
        try {
            FileUtil.writeBytes(imageData, imagePath);
        } catch (Exception e) {
            log.error("淇濆瓨鍥剧墖鍒皗}澶辫触", imagePath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "淇濆瓨鍥剧墖澶辫触");
        }
    }

    private static void compressImage(String originalImagePath, String compressedImagePath) {
        final float compressionQuality = 0.3f;
        try {
            ImgUtil.compress(
                    FileUtil.file(originalImagePath),
                    FileUtil.file(compressedImagePath),
                    compressionQuality
            );
        } catch (Exception e) {
            log.error("鍘嬬缉鍥剧墖澶辫触: {} -> {}", originalImagePath, compressedImagePath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "鍘嬬缉鍥剧墖澶辫触");
        }
    }

    private static void waitForPageLoad(WebDriver driver) {
        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            wait.until(webDriver ->
                    ((JavascriptExecutor) webDriver).executeScript("return document.readyState")
                            .equals("complete")
            );
            Thread.sleep(2000);
            log.info("椤甸潰鍔犺浇瀹屾垚");
        } catch (Exception e) {
            log.error("绛夊緟椤甸潰鍔犺浇鏃跺嚭鐜板紓甯革紝缁х画鎵ц鎴浘", e);
        }
    }
}
