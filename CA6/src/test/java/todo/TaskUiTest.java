package todo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openqa.selenium.support.ui.ExpectedConditions.numberOfElementsToBe;
import static org.openqa.selenium.support.ui.ExpectedConditions.stalenessOf;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskUiTest {

    @LocalServerPort
    private int port;

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.parseBoolean(System.getProperty("headless", "true"))) {
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        driver.get("http://localhost:" + port);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void addedTaskIsVisibleAndSurvivesReload() {
        String title = "خرید کتاب " + UUID.randomUUID();
        WebElement row = addTask(title);
        By savedRow = rowById(row);

        assertEquals(title, row.findElement(By.className("task-title")).getText());
        assertEquals("", driver.findElement(By.id("task-title")).getDomProperty("value"));

        driver.navigate().refresh();
        WebElement reloaded = wait.until(visibilityOfElementLocated(savedRow));
        assertEquals(title, reloaded.findElement(By.className("task-title")).getText());
    }

    @Test
    void deletingOneTaskKeepsTheOtherTaskWithTheSameTitle() {
        String title = "تمرین " + UUID.randomUUID();
        By kept = rowById(addTask(title));
        WebElement target = addTask(title);
        By deleted = rowById(target);

        target.findElement(By.className("delete-task")).click();
        wait.until(stalenessOf(target));
        assertTrue(driver.findElements(deleted).isEmpty());
        assertTrue(driver.findElement(kept).isDisplayed());

        driver.navigate().refresh();
        // Wait for the list to load before asserting that a row is absent.
        WebElement remaining = wait.until(visibilityOfElementLocated(kept));
        assertEquals(title, remaining.findElement(By.className("task-title")).getText());
        assertTrue(driver.findElements(deleted).isEmpty());
    }

    private WebElement addTask(String title) {
        By rows = By.xpath("//ul[@id='task-list']/li[span[text()='" + title + "']]");
        int previousCount = driver.findElements(rows).size();
        driver.findElement(By.id("task-title")).sendKeys(title);
        driver.findElement(By.id("add-task")).click();
        return wait.until(numberOfElementsToBe(rows, previousCount + 1)).get(previousCount);
    }

    private By rowById(WebElement row) {
        return By.cssSelector("#task-list li[data-id='" + row.getDomAttribute("data-id") + "']");
    }
}
