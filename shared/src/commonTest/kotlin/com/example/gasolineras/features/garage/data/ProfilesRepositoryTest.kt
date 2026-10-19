package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.platform.moveReplacing
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.features.garage.data.ProfilesRepositoryImpl
import com.example.gasolineras.testing.FakeClock
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfilesRepositoryTest {
    private val clock = FakeClock()

    private fun newDir(): String =
        Path(SystemTemporaryDirectory, "perfiles-test-${Random.nextLong()}").also {
            SystemFileSystem.createDirectories(it)
        }.toString()

    private fun write(dir: String, name: String, text: String) {
        SystemFileSystem.sink(Path(dir, name)).buffered().use { it.writeString(text) }
    }

    private fun exists(dir: String, name: String): Boolean = SystemFileSystem.exists(Path(dir, name))

    @Test
    fun `given a new profile when creating then activating and updating then a re-read returns the changes`() {
        val dir = newDir()
        var n = 0
        val repo = ProfilesRepositoryImpl(dir, ids = IdGenerator { "id${n++}" }, clock = clock)
        val van = repo.create("Furgo", VehicleType.VAN, Vehicle(tankLiters = 80), SearchPreferences(FuelType.DIESEL_A))
        repo.activate(van)
        repo.refresh(repo.profiles.value.active.copy(name = "Furgo curro"))
        val reread = ProfilesRepositoryImpl(dir, ids = IdGenerator { "zz" }, clock = clock).profiles.value
        assertEquals(2, reread.items.size)
        assertEquals(van, reread.activeId)
        assertEquals("Furgo curro", reread.active.name)
    }

    @Test
    fun `given a single profile when deleting it then it is kept`() {
        val repo = ProfilesRepositoryImpl(newDir(), ids = IdGenerator { "solo" }, clock = clock)
        assertFalse(repo.delete("solo"))
        assertEquals(1, repo.profiles.value.items.size)
    }

    @Test
    fun `given the active profile when deleting it then the first one becomes active`() {
        var n = 0
        val repo = ProfilesRepositoryImpl(newDir(), ids = IdGenerator { "p${n++}" }, clock = clock)
        val another = repo.create("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.GASOLINE_95_E5))
        repo.activate(another)
        assertTrue(repo.delete(another))
        assertEquals("p0", repo.profiles.value.activeId)
    }

    @Test
    fun `given a corrupt json when reading then it is set aside and a fresh start is made`() {
        val dir = newDir()
        write(dir, "profiles.json", "{esto no es json")
        val repo = ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = FakeClock(1234L))
        assertEquals(1, repo.profiles.value.items.size)
        assertTrue(exists(dir, "profiles.json.corrupt-1234"))
    }

    @Test
    fun `given a new corrupt file when setting aside then the previous backup is not overwritten`() {
        val dir = newDir()
        write(dir, "profiles.json.corrupt-1", "viejo")
        write(dir, "profiles.json", "{roto")
        ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = FakeClock(2L))
        assertTrue(exists(dir, "profiles.json.corrupt-1"))
        assertTrue(exists(dir, "profiles.json.corrupt-2"))
    }

    @Test
    fun `given a profile with an unknown fuel when reading then the other profiles survive`() {
        val dir = newDir()
        write(
            dir, "profiles.json",
            """{"items":[""" +
                """{"id":"a","name":"Bueno","vehicle":{},"search":{"fuel":"DIESEL_A"}},""" +
                """{"id":"b","name":"Raro","vehicle":{},"search":{"fuel":"INVENTADO"}}""" +
                """],"activeId":"b","somethingElse":1}"""
        )
        val p = ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = clock).profiles.value
        assertEquals(listOf("a"), p.items.map { it.id })
        assertEquals("a", p.activeId)
        assertTrue(SystemFileSystem.list(Path(dir)).none { it.name.startsWith("profiles.json.corrupto") })
    }

    @Test
    fun `given enums with invalid values when reading then defaults are coerced`() {
        val dir = newDir()
        write(
            dir, "profiles.json",
            """{"items":[{"id":"a","name":"X","type":"TRACTOR","vehicle":{},""" +
                """"search":{"fuel":"LPG","sortOrder":"RARO"}}],"activeId":"a"}"""
        )
        val p = ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = clock).profiles.value
        assertEquals(VehicleType.CAR, p.active.type)
        assertEquals(FuelType.LPG, p.active.search.fuel)
    }

    @Test
    fun `given only invalid profiles when reading then the file counts as corrupt`() {
        val dir = newDir()
        write(
            dir, "profiles.json",
            """{"items":[{"id":"b","name":"Raro","vehicle":{},"search":{"fuel":"INVENTADO"}}],"activeId":"b"}"""
        )
        val repo = ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = FakeClock(7L))
        assertEquals(listOf("n"), repo.profiles.value.items.map { it.id })
        assertTrue(exists(dir, "profiles.json.corrupt-7"))
    }

    @Test
    fun `given a default profile when writing then default values are written`() {
        val dir = newDir()
        ProfilesRepositoryImpl(dir, ids = IdGenerator { "n" }, clock = clock)
        val text = SystemFileSystem.source(Path(dir, "profiles.json")).buffered().use { it.readString() }
        assertTrue("\"radiusKm\"" in text, text)
        assertTrue("\"sortOrder\"" in text, text)
        assertTrue("\"tankLiters\"" in text, text)
        assertFalse(exists(dir, "profiles.json.tmp"))
    }

    @Test
    fun `given an existing destination when moving with replacement then it is overwritten`() {
        val dir = newDir()
        write(dir, "a", "nuevo")
        write(dir, "b", "viejo")
        moveReplacing(Path(dir, "a").toString(), Path(dir, "b").toString())
        assertFalse(exists(dir, "a"))
        assertEquals("nuevo", SystemFileSystem.source(Path(dir, "b")).buffered().use { it.readString() })
    }

    @Test
    fun `given a long padded name when saving then it is trimmed and limited`() {
        var n = 0
        val repo = ProfilesRepositoryImpl(newDir(), ids = IdGenerator { "q${n++}" }, clock = clock)
        val id = repo.create("   " + "x".repeat(40) + "  ", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
        assertEquals(24, repo.profiles.value.items.first { it.id == id }.name.length)
    }

    @Test
    fun `given no file when starting then there is one default profile`() {
        val p = ProfilesRepositoryImpl(newDir(), ids = IdGenerator { "x" }, clock = clock).profiles.value
        assertEquals(SortOrder.BEST, p.active.search.sortOrder)
    }

}
