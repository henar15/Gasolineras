package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.LocationState
import kotlin.test.Test
import kotlin.test.assertEquals

class LocationRepositoryTest {

    private val repository = LocationRepositoryImpl()

    @Test
    fun `given a new repository when reading the state then the location is unknown`() {
        assertEquals(LocationState.Unknown, repository.state.value)
    }

    @Test
    fun `given no position when it is requested then the state is requesting`() {
        // WHEN
        repository.onRequested()

        // THEN
        assertEquals(LocationState.Requesting, repository.state.value)
    }

    @Test
    fun `given a known position when it is requested again then the position is kept`() {
        // GIVEN
        repository.onResult(LocationResult.Ok(40.0, -3.0))

        // WHEN
        repository.onRequested()

        // THEN
        assertEquals(LocationState.Available(40.0, -3.0), repository.state.value)
    }

    @Test
    fun `given a reading when it arrives then the position is available`() {
        // WHEN
        repository.onResult(LocationResult.Ok(40.0, -3.0))

        // THEN
        assertEquals(LocationState.Available(40.0, -3.0), repository.state.value)
    }

    @Test
    fun `given a position when a reading arrives under 300 m away then the position does not change`() {
        // GIVEN
        repository.onResult(LocationResult.Ok(40.0, -3.0))

        // WHEN: about 110 m north
        repository.onResult(LocationResult.Ok(40.001, -3.0))

        // THEN
        assertEquals(LocationState.Available(40.0, -3.0), repository.state.value)
    }

    @Test
    fun `given a position when a reading arrives over 300 m away then the position moves`() {
        // GIVEN
        repository.onResult(LocationResult.Ok(40.0, -3.0))

        // WHEN: about 560 m north
        repository.onResult(LocationResult.Ok(40.005, -3.0))

        // THEN
        assertEquals(LocationState.Available(40.005, -3.0), repository.state.value)
    }

    @Test
    fun `given the permission is denied when the result arrives then the state is denied`() {
        // WHEN
        repository.onResult(LocationResult.PermissionDenied)

        // THEN
        assertEquals(LocationState.Denied, repository.state.value)
    }

    @Test
    fun `given a position when a fresh reading fails then the position is kept`() {
        // GIVEN
        repository.onResult(LocationResult.Ok(40.0, -3.0))

        // WHEN
        repository.onResult(LocationResult.Unavailable)

        // THEN
        assertEquals(LocationState.Available(40.0, -3.0), repository.state.value)
    }

    @Test
    fun `given no position when the reading is unavailable then the state is unavailable`() {
        // WHEN
        repository.onResult(LocationResult.Unavailable)

        // THEN
        assertEquals(LocationState.Unavailable, repository.state.value)
    }
}
