# Changelog

All notable changes to **CodeBBS** are documented in this file.

## [1.0.0] - 2026-12-25

### Highlights
- **Modern LTS Baseline**: Upgraded to **Java 17**, **Spring Boot 3.4.5**, **MyBatis 3.0.4**, and **Flyway** (`V1`–`V4` auto-migration) with zero external CDN dependencies (self-contained WebJars + single-JAR packaging).
- **Full-Stack Bilingual UI (EN / 中文)**: Complete English & Simplified Chinese internationalization across templates, validation messages, exceptions, notifications, and JS dialogs with one-click switching and browser locale auto-detection.
- **Server-Side Markdown Rendering & SEO Suite**:
  - Added `MarkdownService` (CommonMark GFM tables/strikethrough/autolink + Jsoup XSS safelist sanitization) for zero-FOUC, crawlable post and comment HTML rendering while preserving client-side syntax highlighting, one-click copy, and sticky TOC.
  - Added semantic `<h1>` headings, dynamic `<meta name="description">`, canonical URLs, Open Graph / Twitter Cards, and JSON-LD `DiscussionForumPosting` structured data.
  - Added `/robots.txt`, dynamic `/sitemap.xml`, `/rss.xml` (RSS 2.0), and `/health` endpoints.
- **Complete Community & Admin Loop**:
  - Local BCrypt auth + optional GitHub OAuth, password recovery via SMTP or one-time token, public member profiles (`/user/{id}`), post categories/likes/bookmarks, Markdown comments with author/admin deletion, and cascading cleanup on post delete.
  - Paginated Admin Console (`/admin`) for post moderation (pin/feature/delete), member role & password management, and database-backed community tag management.
  - Redis `@RateLimit` protection with fail-open degradation, plus optional OpenAI-compatible AI assistant (24h cached TL;DR summaries & smart tag suggestions).
- **Pluggable Storage & Container Hardening**:
  - Three-in-one `StorageProvider` supporting **MySQL `LONGBLOB`** (default), **Local filesystem**, and **S3-compatible object storage** (MinIO / AWS S3 / OSS / Cloudflare R2).
  - Added `SameSite=Lax` + configurable `Secure` auth cookies, `.dockerignore`, non-root Alpine `Dockerfile` with `HEALTHCHECK`, and full-stack `docker compose --profile app` support.
