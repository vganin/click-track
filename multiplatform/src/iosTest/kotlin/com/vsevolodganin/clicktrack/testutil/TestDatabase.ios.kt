package com.vsevolodganin.clicktrack.testutil

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.inMemoryDriver
import com.vsevolodganin.clicktrack.Database

actual fun createInMemorySqlDriver(): SqlDriver = inMemoryDriver(Database.Schema)
