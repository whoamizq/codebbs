# Contributing to CodeBBS

Thank you for your interest in contributing to **CodeBBS**! Bug reports, documentation improvements, translations, and pull requests are all welcome.

## Development Setup

1. Ensure **JDK 17+** and **Docker** (for MySQL 8 & Redis 7) are installed.
2. Start local infrastructure:
   ```bash
   docker compose up -d
   ```
3. Copy `src/main/resources/application-local.yml.example` to `src/main/resources/application-local.yml` (git-ignored) if you need custom local overrides.
4. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
5. Run tests before submitting a PR:
   ```bash
   ./mvnw clean test
   ```

## Guidelines

- **Database changes**: Always add a new numbered Flyway migration under `src/main/resources/db/migration/` (e.g. `V5__...sql`). Never modify already-released migration files. Use lowercase table and column names for Linux MySQL compatibility.
- **Internationalization (i18n)**: Keep `messages.properties` (English) and `messages_zh.properties` (Simplified Chinese) in sync whenever adding or editing user-facing copy.
- **Security**:
  - Never commit secrets, API keys, or `application-local.yml`.
  - All user-submitted Markdown rendered to HTML must pass through `MarkdownService` (CommonMark + Jsoup safelist).
  - Protect state-changing endpoints with authentication/ownership checks and `@RateLimit` where appropriate.
- **Commits & PRs**: Use clear, concise commit messages (e.g. `feat: ...`, `fix: ...`, `docs: ...`) and include unit tests covering new behavior.

## License

By contributing to CodeBBS, you agree that your contributions will be licensed under the [MIT License](LICENSE).
