package com.vsevolodganin.clicktrack.sync

import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.premade.PreMadeClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository.Const.NO_APP_VERSION_CODE
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class SyncRepositoryTest {
    private val phone = Device()
    private val watch = Device()

    private val song = ClickTrack(name = "Song", cues = listOf(DefaultCue), loop = false)

    @Test
    fun `given click tracks on both devices when syncing then both have all of them in the same order`() = runTest {
        phone.clickTracks.insert(song.copy(name = "Phone 1"))
        phone.clickTracks.insert(song.copy(name = "Phone 2"))
        watch.clickTracks.insert(song.copy(name = "Watch"))

        sync()

        assertEquals(setOf("Phone 1", "Phone 2", "Watch"), phone.names().toSet())
        assertEquals(phone.names(), watch.names())
    }

    @Test
    fun `given synced click track when changing it on one device then the other gets the change`() = runTest {
        phone.clickTracks.insert(song)
        sync()

        watch.clickTracks.update(watch.idOf("Song"), song.copy(name = "Renamed"))
        sync()

        assertEquals(listOf("Renamed"), phone.names())
        assertEquals(listOf("Renamed"), watch.names())
    }

    @Test
    fun `given synced click track when changing it on both devices then both versions are kept once`() = runTest {
        phone.clickTracks.insert(song)
        sync()

        phone.clickTracks.update(phone.idOf("Song"), song.copy(name = "From phone"))
        watch.clickTracks.update(watch.idOf("Song"), song.copy(name = "From watch"))
        watch.clickTracks.update(watch.idOf("From watch"), song.copy(name = "Newest from watch"))
        repeat(3) { sync() }

        assertEquals(setOf("Newest from watch", "From phone (2)"), phone.names().toSet())
        assertEquals(phone.names(), watch.names())
    }

    @Test
    fun `given synced click track when making the same change on both devices then there is no copy`() = runTest {
        phone.clickTracks.insert(song)
        sync()

        phone.clickTracks.update(phone.idOf("Song"), song.copy(name = "Renamed"))
        watch.clickTracks.update(watch.idOf("Song"), song.copy(name = "Renamed"))
        sync()

        assertEquals(listOf("Renamed"), phone.names())
        assertEquals(listOf("Renamed"), watch.names())
    }

    @Test
    fun `given synced click track when removing it on one device then it is removed on the other`() = runTest {
        phone.clickTracks.insert(song)
        sync()

        phone.clickTracks.remove(listOf(phone.idOf("Song")))
        sync()

        assertEquals(emptyList(), phone.names())
        assertEquals(emptyList(), watch.names())
    }

    @Test
    fun `given click track removed on one device when it was changed on the other then the change wins`() = runTest {
        phone.clickTracks.insert(song)
        sync()

        watch.clickTracks.update(watch.idOf("Song"), song.copy(name = "Renamed"))
        phone.clickTracks.remove(listOf(phone.idOf("Song")))
        sync()

        assertEquals(listOf("Renamed"), phone.names())
        assertEquals(listOf("Renamed"), watch.names())
    }

    @Test
    fun `given synced removal when undoing it then the click track returns on both devices`() = runTest {
        phone.clickTracks.insert(song)
        sync()
        val removed = phone.clickTracks.remove(listOf(phone.idOf("Song")))
        sync()

        phone.clickTracks.restore(removed)
        sync()

        assertEquals(listOf("Song"), phone.names())
        assertEquals(listOf("Song"), watch.names())
    }

    @Test
    fun `given synced click tracks when reordering on one device then the other gets the order`() = runTest {
        listOf("A", "B", "C").forEach { phone.clickTracks.insert(song.copy(name = it)) }
        sync()

        watch.clickTracks.updateOrdering(listOf("C", "A", "B").map { watch.idOf(it) })
        phone.clickTracks.insert(song.copy(name = "D"))
        sync()

        assertEquals(listOf("C", "A", "B", "D"), phone.names())
        assertEquals(phone.names(), watch.names())
    }

    @Test
    fun `given pre-made click tracks on both devices when syncing then they are not doubled`() = runTest {
        phone.clickTracks.migrate(NO_APP_VERSION_CODE, 1)
        watch.clickTracks.migrate(NO_APP_VERSION_CODE, 1)

        sync()

        assertEquals(PreMadeClickTracks.DATA.map { it.name }, phone.names())
        assertEquals(PreMadeClickTracks.DATA.map { it.name }, watch.names())
    }

    @Test
    fun `given install from before sync when syncing with a new watch then removed pre-made click tracks do not return`() = runTest {
        phone.insertFromBeforeSync(PreMadeClickTracks.DATA[0])
        phone.insertFromBeforeSync(PreMadeClickTracks.DATA[1].copy(name = "Edited"))
        watch.clickTracks.migrate(NO_APP_VERSION_CODE, 1)

        sync()

        assertEquals(setOf(PreMadeClickTracks.DATA[0].name, "Edited"), phone.names().toSet())
        assertEquals(phone.names(), watch.names())
    }

    @Test
    fun `given unknown field in a received click track when merging then it is kept`() = runTest {
        val value = Json.encodeToString(song).replaceFirst("{", """{"fromTheFuture":1,""")
        val state = SyncState(
            deviceId = "future",
            clickTracks = listOf(SyncedClickTrack("id", SyncVersion().changedOn("future"), 1, value)),
            orderChangedAt = 0,
            settings = emptyMap(),
        )

        phone.sync.merge(state)

        assertEquals(value, phone.sync.state().clickTracks.single { it.id == "id" }.value)
    }

    @Test
    fun `given unreadable click track in a received state when merging then it is skipped`() = runTest {
        val state = SyncState(
            deviceId = "future",
            clickTracks = listOf(SyncedClickTrack("id", SyncVersion().changedOn("future"), 1, "{}")),
            orderChangedAt = 0,
            settings = emptyMap(),
        )

        phone.sync.merge(state)

        assertEquals(emptyList(), phone.names())
    }

    @Test
    fun `given changed setting on a used phone when syncing with a new watch then the phone wins`() = runTest {
        phone.preferences.metronomeBpm.value = 97.bpm

        sync()

        assertEquals(97.bpm, phone.preferences.metronomeBpm.value)
        assertEquals(97.bpm, watch.preferences.metronomeBpm.value)
    }

    @Test
    fun `given synced settings when changing them on both devices then the newest value of each wins`() = runTest {
        sync()

        phone.preferences.metronomeBpm.value = 97.bpm
        phone.sync.state()
        watch.preferences.metronomeBpm.value = 140.bpm
        watch.preferences.polyrhythm.value = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 5, layer2 = 4)
        watch.sync.state()
        watch.preferences.metronomeBpm.value = 141.bpm
        sync()

        assertEquals(141.bpm, phone.preferences.metronomeBpm.value)
        assertEquals(TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 5, layer2 = 4), phone.preferences.polyrhythm.value)
    }

    @Test
    fun `given own sounds chosen on the phone when syncing then the phone keeps them and the watch keeps its own`() = runTest {
        phone.preferences.selectedSoundsId.value = ClickSoundsId.Database(1)

        sync()

        assertEquals(ClickSoundsId.Database(1), phone.preferences.selectedSoundsId.value)
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP), watch.preferences.selectedSoundsId.value)
    }

    @Test
    fun `given synced devices when syncing again then nothing changes`() = runTest {
        phone.clickTracks.insert(song)
        watch.clickTracks.insert(song.copy(name = "Other"))
        repeat(2) { sync() }
        val before = phone.sync.state() to watch.sync.state()

        sync()

        assertEquals(before, phone.sync.state() to watch.sync.state())
    }

    private suspend fun sync() {
        val phoneState = phone.sync.state()
        val watchState = watch.sync.state()
        watch.sync.merge(phoneState)
        phone.sync.merge(watchState)
    }

    private class Device {
        val database = createTestDatabase()
        val preferences = TestUserPreferences().repository
        val clickTracks = ClickTrackRepository(database, Json)
        val sync = SyncRepository(database, preferences, SyncedPreferences(preferences, Json), Json { ignoreUnknownKeys = true })

        suspend fun names(): List<String> = clickTracks.getAll().first().map { it.value.name }

        suspend fun idOf(name: String): ClickTrackId.Database = clickTracks.getAll().first().single { it.value.name == name }.id

        fun insertFromBeforeSync(clickTrack: ClickTrack) {
            database.sqlClickTrackQueries.insert(
                name = clickTrack.name,
                serializedValue = Json.encodeToString(clickTrack),
                ordinal = database.sqlClickTrackQueries.getCount().executeAsOne(),
                syncId = "random ${clickTrack.name}",
                version = "{}",
                changedAt = 0,
            )
        }
    }
}
