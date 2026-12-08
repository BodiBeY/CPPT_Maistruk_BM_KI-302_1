package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Перевіряє, що Maven підставив версію і номер збірки у version.properties. */
class BuildInfoTest {

    /* Перевіряє формат версії разом із номером збірки. */
    @Test
    void versionContainsProjectVersionAndBuildNumber() {
        String version = BuildInfo.version();
        // Якби фільтрування не спрацювало, тут був би текст ${project.version}+${build.number}.
        assertTrue(version.matches("\\d+\\.\\d+\\.\\d+\\+\\w+"),
                "Неочікуваний формат версії: %s".formatted(version));
    }
}
