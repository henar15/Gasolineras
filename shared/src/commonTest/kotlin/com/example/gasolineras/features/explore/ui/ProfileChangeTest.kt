package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileChangeTest {
    private val golf = VehicleProfile(
        id = "a", name = "Golf", vehicle = Vehicle(tankLiters = 50),
        search = SearchPreferences(FuelType.DIESEL_A, SortOrder.PRICE, 10, emptySet())
    )
    /** Lo que el usuario tiene puesto ahora en Explorar (distinto del perfil salvo que se diga). */
    private val exploring = SearchPreferences(FuelType.GASOLINE_95_E5, SortOrder.DISTANCE, 25, setOf("REPSOL"))

    @Test
    fun `given no applied profile when a profile arrives then it is applied`() {
        assertEquals(ProfileChange.APPLY, profileChange(null, golf, null))
        // Arranque en frio: aunque haya una marca que coincida, hay que aplicar (coche, texto y zona).
        assertEquals(ProfileChange.APPLY, profileChange(null, golf, PendingSave(golf.id, golf.search)))
    }

    @Test
    fun `given another profile when it arrives then it is applied`() {
        assertEquals(ProfileChange.APPLY, profileChange(golf, golf.copy(id = "b", search = exploring), null))
    }

    @Test
    fun `given another profile with the same preferences when it arrives then it is applied too`() {
        // Elegir otro coche con los valores por defecto debe limpiar texto y zona y cerrar la ficha.
        assertEquals(ProfileChange.APPLY, profileChange(golf, golf.copy(id = "b"), null))
    }

    @Test
    fun `given preferences edited in the editor when saved then they are applied`() {
        val another = golf.copy(search = golf.search.copy(sortOrder = SortOrder.DISTANCE))
        assertEquals(ProfileChange.APPLY, profileChange(golf, another, null))
    }

    @Test
    fun `given only the car changed when it arrives then filters are untouched`() {
        val another = golf.copy(vehicle = golf.vehicle.copy(tankLiters = 60))
        assertEquals(ProfileChange.VEHICLE_ONLY, profileChange(golf, another, null))
    }

    @Test
    fun `given the current profile when saving into it then the exploration is kept`() {
        val saved = golf.copy(search = exploring)
        assertEquals(ProfileChange.VEHICLE_ONLY, profileChange(golf, saved, PendingSave("a", exploring)))
    }

    @Test
    fun `given another profile when saving into it then the exploration is kept`() {
        val another = golf.copy(id = "b", search = exploring)
        assertEquals(ProfileChange.VEHICLE_ONLY, profileChange(golf, another, PendingSave("b", exploring)))
    }

    @Test
    fun `given a new profile with the current search when created then the exploration is kept`() {
        val fresh = golf.copy(id = "b", name = "Nuevo", search = exploring)
        // El id lo genera el repositorio: la marca sin id casa con cualquier perfil distinto del aplicado.
        assertEquals(ProfileChange.VEHICLE_ONLY, profileChange(golf, fresh, PendingSave(null, exploring)))
    }

    @Test
    fun `given a brand that does not match when deciding then applying is not prevented`() {
        val another = golf.copy(id = "b", search = exploring)
        // Otro id, otra busqueda o una marca sin id para el mismo perfil: se aplica.
        assertEquals(ProfileChange.APPLY, profileChange(golf, another, PendingSave("c", exploring)))
        assertEquals(ProfileChange.APPLY, profileChange(golf, another, PendingSave("b", golf.search)))
        val same = golf.copy(search = exploring)
        assertEquals(ProfileChange.APPLY, profileChange(golf, same, PendingSave(null, exploring)))
    }

    @Test
    fun `given the same profile re-emitted when it arrives then nothing happens`() {
        // Rotar relanza el efecto con una copia igual; renombrar tampoco afecta a Explorar.
        assertEquals(ProfileChange.NONE, profileChange(golf, golf.copy(), null))
        assertEquals(ProfileChange.NONE, profileChange(golf, golf.copy(name = "Mi Golf"), null))
    }
}
