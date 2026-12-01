package com.vsevolodganin.clicktrack.testutil

import app.cash.sqldelight.db.SqlDriver
import com.vsevolodganin.clicktrack.Database

expect fun createInMemorySqlDriver(): SqlDriver

fun createTestDatabase(): Database = Database(createInMemorySqlDriver())
