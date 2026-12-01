package com.vsevolodganin.clicktrack.testutil

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.vsevolodganin.clicktrack.Database

actual fun createInMemorySqlDriver(): SqlDriver {
    Class.forName("org.sqlite.JDBC")
    return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also(Database.Schema::create)
}
