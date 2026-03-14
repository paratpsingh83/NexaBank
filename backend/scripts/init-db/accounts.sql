-- Init script for banking_accounts database
-- Flyway will handle actual migrations
-- This just ensures charset is correct
ALTER DATABASE banking_accounts CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
