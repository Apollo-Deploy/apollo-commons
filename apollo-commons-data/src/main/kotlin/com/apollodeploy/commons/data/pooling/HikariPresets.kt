package com.apollodeploy.commons.data.pooling

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource

/**
 * Pre-configured HikariCP pool factory presets for common Apollo workload types.
 *
 * Choose the right preset and override individual properties as needed via
 * the [customize] block.
 *
 * ## Presets
 * | Preset    | poolSize | statementTimeout | idleTimeout | Intended use                     |
 * |-----------|----------|-----------------|-------------|----------------------------------|
 * | `oltp`    | 10       | 30 s            | 10 s        | API request handlers             |
 * | `worker`  | 5        | 120 s           | 30 s        | Background jobs and consumers    |
 * | `analytics` | 3     | 300 s           | 60 s        | Reporting and aggregate queries  |
 *
 * ## Usage
 * ```kotlin
 * val ds = HikariPresets.oltp(
 *     jdbcUrl  = "jdbc:postgresql://localhost:5432/mydb",
 *     username = "user",
 *     password = "secret",
 * )
 *
 * // Override specific settings:
 * val ds = HikariPresets.worker(jdbcUrl, user, pass) {
 *     maximumPoolSize = 8
 * }
 * ```
 */
object HikariPresets {
    /** Optimised for low-latency OLTP request handlers. */
    fun oltp(
        jdbcUrl: String,
        username: String,
        password: String,
        applicationName: String = "apollo-api",
        customize: HikariConfig.() -> Unit = {},
    ): HikariDataSource =
        build(
            jdbcUrl = jdbcUrl,
            username = username,
            password = password,
            applicationName = applicationName,
            maximumPoolSize = 10,
            idleTimeoutMs = 10_000L,
            connectionTimeoutMs = 3_000L,
            statementTimeoutMs = 30_000L,
            customize = customize,
        )

    /** Optimised for background workers and message consumers. */
    fun worker(
        jdbcUrl: String,
        username: String,
        password: String,
        applicationName: String = "apollo-worker",
        customize: HikariConfig.() -> Unit = {},
    ): HikariDataSource =
        build(
            jdbcUrl = jdbcUrl,
            username = username,
            password = password,
            applicationName = applicationName,
            maximumPoolSize = 5,
            idleTimeoutMs = 30_000L,
            connectionTimeoutMs = 5_000L,
            statementTimeoutMs = 120_000L,
            customize = customize,
        )

    /** Optimised for analytics and reporting queries. */
    fun analytics(
        jdbcUrl: String,
        username: String,
        password: String,
        applicationName: String = "apollo-analytics",
        customize: HikariConfig.() -> Unit = {},
    ): HikariDataSource =
        build(
            jdbcUrl = jdbcUrl,
            username = username,
            password = password,
            applicationName = applicationName,
            maximumPoolSize = 3,
            idleTimeoutMs = 60_000L,
            connectionTimeoutMs = 10_000L,
            statementTimeoutMs = 300_000L,
            customize = customize,
        )

    /**
     * Builds a standard PostgreSQL JDBC URL.
     *
     * @param sslMode Pass `"disable"` or blank to omit the sslmode parameter.
     */
    fun jdbcUrl(
        host: String,
        port: Int = 5432,
        database: String,
        sslMode: String = "disable",
    ): String {
        val base = "jdbc:postgresql://$host:$port/$database"
        return if (sslMode.isNotBlank() && !sslMode.equals("disable", ignoreCase = true)) {
            "$base?sslmode=$sslMode"
        } else {
            base
        }
    }

    private fun build(
        jdbcUrl: String,
        username: String,
        password: String,
        applicationName: String,
        maximumPoolSize: Int,
        idleTimeoutMs: Long,
        connectionTimeoutMs: Long,
        statementTimeoutMs: Long,
        customize: HikariConfig.() -> Unit,
    ): HikariDataSource {
        val config =
            HikariConfig().apply {
                this.jdbcUrl = jdbcUrl
                this.username = username
                if (password.isNotBlank()) this.password = password
                this.maximumPoolSize = maximumPoolSize
                idleTimeout = idleTimeoutMs
                connectionTimeout = connectionTimeoutMs
                isAutoCommit = true
                addDataSourceProperty("statement_timeout", statementTimeoutMs.toString())
                addDataSourceProperty("ApplicationName", applicationName)
                customize()
            }
        return HikariDataSource(config)
    }
}
