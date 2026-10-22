package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Characterization of the on-disk ProtoBuf cache format. The pinned bytes guard against a serialization library
 * upgrade silently changing the wire format (an incompatible change would otherwise only show up as unreadable
 * caches on users' devices).
 */
class CacheCodecTest {

    private val listing = StationListing(
        date = "d1",
        stations = listOf(
            Station(
                id = "1", brandLabel = "BL", brand = "BR", address = "AD", postalCode = "28001",
                locality = "LO", municipality = "MU", province = "PR", provinceId = "28", municipalityId = "43",
                margin = "D", schedule = "24H", latitude = 40.5, longitude = -3.5,
                prices = mapOf(FuelType.GASOLINE_95_E5 to 1.5, FuelType.DIESEL_A to 1.25)
            ),
            Station(
                id = "2", brandLabel = "", brand = "", address = "", postalCode = "", locality = "",
                municipality = "", province = "", provinceId = "", municipalityId = "", margin = "",
                schedule = "", latitude = null, longitude = null,
                prices = emptyMap()
            )
        )
    )

    @Test
    fun `given a small listing when encoding then the bytes match the pinned ProtoBuf format`() {
        // GIVEN a listing with a full station (two fuels, packed Int and Double) and an empty one without coordinates
        // WHEN encoding it
        val bytes = listing.toCacheBytes()

        // THEN the output is exactly the pinned wire format
        assertEquals(EXPECTED_HEX, bytes.toHex())
    }

    @Test
    fun `given the pinned bytes when decoding then they restore the original listing`() {
        // GIVEN bytes written by the format as it was before any serialization library upgrade
        val bytes = EXPECTED_HEX.hexToBytes()

        // WHEN decoding them
        val decoded = bytes.toListing()

        // THEN the listing is the original one, with null coordinates restored from NaN
        assertEquals(listing, decoded)
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    private fun String.hexToBytes(): ByteArray =
        ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private companion object {
        /*
         * Hand-checked decoding (tag = field * 8 + wire type):
         *  0a 02 "d1"                         field 1 (date), string
         *  12 5b ...                          field 2 (stations), message of 91 bytes:
         *    0a 01 "1" | 12 "BL" | 1a "BR" | 22 "AD" | 2a "28001" | 32 "LO" | 3a "MU" | 42 "PR" | 4a "24H"
         *    51 <40.5 LE> | 59 <-3.5 LE>      fields 10 and 11, fixed 64-bit Doubles
         *    62 02 00 08                      field 12, packed Ints: ordinals 0 (GASOLINE_95_E5) and 8 (DIESEL_A)
         *    6a 10 <1.5 LE> <1.25 LE>         field 13, packed Doubles
         *    72 "28" | 7a "43" | 82 01 "D"    fields 14, 15, 16
         *  12 2c ...                          second station: empty strings, coordinates 7ff8... (NaN),
         *                                     empty packed lists omitted
         */
        const val EXPECTED_HEX =
            "0a026431125b0a01311202424c1a024252220241442a05323830303132024c4f3a024d55420250524a0332344851" +
                "0000000000404440590000000000000cc0620200086a10000000000000f83f000000000000f43f720232387a0234" +
                "3382010144122c0a013212001a0022002a0032003a0042004a0051000000000000f87f59000000000000f87f72007a" +
                "00820100"
    }
}
