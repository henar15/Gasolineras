package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.SearchPreferences
import com.example.gasolineras.domain.model.VehicleType
import com.example.gasolineras.ui.list.SortOrder
import com.example.gasolineras.domain.model.Vehicle
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import com.example.gasolineras.platform.moveReplacing
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfilesRepositoryTest {
    private fun newDir(): String =
        Path(SystemTemporaryDirectory, "perfiles-test-${Random.nextLong()}").also {
            SystemFileSystem.createDirectories(it)
        }.toString()

    private fun write(dir: String, name: String, text: String) {
        SystemFileSystem.sink(Path(dir, name)).buffered().use { it.writeString(text) }
    }

    private fun exists(dir: String, name: String): Boolean = SystemFileSystem.exists(Path(dir, name))

    @Test
    fun `given no profiles file when reading then the car from settings is migrated`() {
        val dir = newDir()
        val repo = ProfilesRepository(dir, legacyCar = Vehicle(tankLiters = 60), newId = { "id1" })
        val p = repo.profiles.value
        assertEquals(1, p.items.size)
        assertEquals("Mi coche", p.active.name)
        assertEquals(60, p.active.vehicle.tankLiters)
    }

    @Test
    fun `given a new profile when creating then activating and updating then a re-read returns the changes`() {
        val dir = newDir()
        var n = 0
        val repo = ProfilesRepository(dir, Vehicle(), newId = { "id${n++}" })
        val van = repo.create("Furgo", VehicleType.VAN, Vehicle(tankLiters = 80), SearchPreferences(FuelType.DIESEL_A))
        repo.activate(van)
        repo.refresh(repo.profiles.value.active.copy(name = "Furgo curro"))
        val reread = ProfilesRepository(dir, Vehicle(), newId = { "zz" }).profiles.value
        assertEquals(2, reread.items.size)
        assertEquals(van, reread.activeId)
        assertEquals("Furgo curro", reread.active.name)
    }

    @Test
    fun `given a single profile when deleting it then it is kept`() {
        val repo = ProfilesRepository(newDir(), Vehicle(), newId = { "solo" })
        assertFalse(repo.delete("solo"))
        assertEquals(1, repo.profiles.value.items.size)
    }

    @Test
    fun `given the active profile when deleting it then the first one becomes active`() {
        var n = 0
        val repo = ProfilesRepository(newDir(), Vehicle(), newId = { "p${n++}" })
        val another = repo.create("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.GASOLINE_95_E5))
        repo.activate(another)
        assertTrue(repo.delete(another))
        assertEquals("p0", repo.profiles.value.activeId)
    }

    @Test
    fun `given a corrupt json when reading then it is set aside and a fresh start is made`() {
        val dir = newDir()
        write(dir, "perfiles.json", "{esto no es json")
        val repo = ProfilesRepository(dir, Vehicle(), newId = { "n" }, nowMs = { 1234L })
        assertEquals(1, repo.profiles.value.items.size)
        assertTrue(exists(dir, "perfiles.json.corrupto-1234"))
    }

    @Test
    fun `given a new corrupt file when setting aside then the previous backup is not overwritten`() {
        val dir = newDir()
        write(dir, "perfiles.json.corrupto-1", "viejo")
        write(dir, "perfiles.json", "{roto")
        ProfilesRepository(dir, Vehicle(), newId = { "n" }, nowMs = { 2L })
        assertTrue(exists(dir, "perfiles.json.corrupto-1"))
        assertTrue(exists(dir, "perfiles.json.corrupto-2"))
    }

    @Test
    fun `given a profile with an unknown fuel when reading then the other profiles survive`() {
        val dir = newDir()
        write(
            dir, "perfiles.json",
            """{"items":[""" +
                """{"id":"a","name":"Bueno","vehicle":{},"search":{"fuel":"DIESEL_A"}},""" +
                """{"id":"b","name":"Raro","vehicle":{},"search":{"fuel":"INVENTADO"}}""" +
                """],"activeId":"b","somethingElse":1}"""
        )
        val p = ProfilesRepository(dir, Vehicle(), newId = { "n" }).profiles.value
        assertEquals(listOf("a"), p.items.map { it.id })
        assertEquals("a", p.activeId)
        assertTrue(SystemFileSystem.list(Path(dir)).none { it.name.startsWith("perfiles.json.corrupto") })
    }

    @Test
    fun `given enums with invalid values when reading then defaults are coerced`() {
        val dir = newDir()
        write(
            dir, "perfiles.json",
            """{"items":[{"id":"a","name":"X","type":"TRACTOR","vehicle":{},""" +
                """"search":{"fuel":"LPG","sortOrder":"RARO"}}],"activeId":"a"}"""
        )
        val p = ProfilesRepository(dir, Vehicle(), newId = { "n" }).profiles.value
        assertEquals(VehicleType.CAR, p.active.type)
        assertEquals(FuelType.LPG, p.active.search.fuel)
    }

    @Test
    fun `given only invalid profiles when reading then the file counts as corrupt`() {
        val dir = newDir()
        write(
            dir, "perfiles.json",
            """{"items":[{"id":"b","name":"Raro","vehicle":{},"search":{"fuel":"INVENTADO"}}],"activeId":"b"}"""
        )
        val repo = ProfilesRepository(dir, Vehicle(), newId = { "n" }, nowMs = { 7L })
        assertEquals(listOf("n"), repo.profiles.value.items.map { it.id })
        assertTrue(exists(dir, "perfiles.json.corrupto-7"))
    }

    @Test
    fun `given a default profile when writing then default values are written`() {
        val dir = newDir()
        ProfilesRepository(dir, Vehicle(), newId = { "n" })
        val text = SystemFileSystem.source(Path(dir, "perfiles.json")).buffered().use { it.readString() }
        assertTrue("\"radiusKm\"" in text, text)
        assertTrue("\"sortOrder\"" in text, text)
        assertTrue("\"tankLiters\"" in text, text)
        assertFalse(exists(dir, "perfiles.json.tmp"))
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
        val repo = ProfilesRepository(newDir(), Vehicle(), newId = { "q${n++}" })
        val id = repo.create("   " + "x".repeat(40) + "  ", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
        assertEquals(24, repo.profiles.value.items.first { it.id == id }.name.length)
    }

    private val versionOneJsonWithThreeSortOrders =
        """{"items":[""" +
            """{"id":"a","name":"A","type":"CAR","vehicle":{},"search":{"fuel":"DIESEL_A","sortOrder":"EQUILIBRADA","radiusKm":10,"brands":[]}},""" +
            """{"id":"b","name":"B","type":"CAR","vehicle":{},"search":{"fuel":"DIESEL_A","sortOrder":"PRICE","radiusKm":10,"brands":[]}},""" +
            """{"id":"c","name":"C","type":"CAR","vehicle":{},"search":{"fuel":"DIESEL_A","sortOrder":"DISTANCE","radiusKm":10,"brands":[]}}""" +
            """],"activeId":"a"}"""

    @Test
    fun `given version one sort orders when reading then they are migrated`() {
        val dir = newDir()
        write(dir, "perfiles.json", versionOneJsonWithThreeSortOrders)
        val p = ProfilesRepository(dir, Vehicle(), newId = { "x" }).profiles.value
        assertEquals(listOf(SortOrder.BEST, SortOrder.BEST, SortOrder.DISTANCE), p.items.map { it.search.sortOrder })
        assertEquals(2, p.version)
    }

    @Test
    fun `given a migrated file when reading again then the migration is not repeated`() {
        val dir = newDir()
        write(dir, "perfiles.json", versionOneJsonWithThreeSortOrders)
        val repo = ProfilesRepository(dir, Vehicle(), newId = { "x" })
        // El usuario elige Barata a proposito tras la migracion: no debe volver a MEJOR al releer.
        val firstItem = repo.profiles.value.items.first()
        repo.refresh(firstItem.copy(search = firstItem.search.copy(sortOrder = SortOrder.PRICE)))
        val reread = ProfilesRepository(dir, Vehicle(), newId = { "x" }).profiles.value
        assertEquals(SortOrder.PRICE, reread.items.first().search.sortOrder)
    }

    @Test
    fun `given a migration when it finishes then the result is written to disk`() {
        val dir = newDir()
        write(dir, "perfiles.json", versionOneJsonWithThreeSortOrders)
        ProfilesRepository(dir, Vehicle(), newId = { "x" })
        val text = SystemFileSystem.source(Path(dir, "perfiles.json")).buffered().use { it.readString() }
        assertTrue("\"version\":2" in text, text)
        assertFalse("EQUILIBRADA" in text, text)
    }

    @Test
    fun `given a new profile when creating then it is born in version two`() {
        val p = ProfilesRepository(newDir(), Vehicle(), newId = { "x" }).profiles.value
        assertEquals(2, p.version)
        assertEquals(SortOrder.BEST, p.active.search.sortOrder)
    }

    @Test
    fun `given the legacy balanced name when decoding then it reads as best`() {
        // Json estricto (sin coerceInputValues): si @JsonNames no valiera para constantes de enum, lanzaria.
        val readValue = kotlinx.serialization.json.Json.decodeFromString(SortOrder.serializer(), "\"EQUILIBRADA\"")
        assertEquals(SortOrder.BEST, readValue)
    }
}
