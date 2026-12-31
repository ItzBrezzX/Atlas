# Source assembly notes

- Java/resource files were extracted from the supplied `text.txt` code blocks.
- The `CheckConfig` parameter type was corrected from the undefined `Section` to Bukkit's `ConfigurationSection`.
- The source includes complete English and Indonesian message files. Spanish, German, French, Portuguese, Russian, Chinese, Japanese and Turkish files are English fallbacks pending full translation.
- `pom.xml` targets Java 17 and Paper API 1.20.4.
- GitHub Actions runs `mvn clean verify` and publishes the shaded JAR as an artifact only when the build succeeds.
- Build/runtime compatibility has not been verified in this assembly environment.
