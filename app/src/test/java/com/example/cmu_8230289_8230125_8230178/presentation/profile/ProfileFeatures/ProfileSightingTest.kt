package com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures

import com.google.common.truth.Truth.assertThat
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.Date

/** Testa a função utilitária internal parseProfileSighting (conversão de documento Firestore). */
class ProfileSightingTest {

    private fun document(
        id: String = "doc1",
        species: String? = "Pardal",
        latitude: Any? = null,
        longitude: Any? = null,
        createdAt: Timestamp? = null
    ): DocumentSnapshot {
        val doc: DocumentSnapshot = mock()
        whenever(doc.id).thenReturn(id)
        whenever(doc.getString("speciesName")).thenReturn(species)
        whenever(doc.get("latitude")).thenReturn(latitude)
        whenever(doc.get("longitude")).thenReturn(longitude)
        whenever(doc.getTimestamp("createdAt")).thenReturn(createdAt)
        return doc
    }

    @Test
    fun parse_CompleteDocument_MapsAllFields() {
        val timestamp = Timestamp(Date(1_700_000_000_000))
        val result = parseProfileSighting(document(latitude = 41.15, longitude = -8.61, createdAt = timestamp))

        assertThat(result.id).isEqualTo("doc1")
        assertThat(result.speciesName).isEqualTo("Pardal")
        assertThat(result.latitude).isEqualTo(41.15)
        assertThat(result.longitude).isEqualTo(-8.61)
        assertThat(result.createdAt).isEqualTo(timestamp)
    }

    @Test
    fun parse_MissingSpeciesName_UsesUnknownSpeciesLabel() {
        val result = parseProfileSighting(document(species = null))
        assertThat(result.speciesName).isEqualTo("Espécie desconhecida")
    }

    @Test
    fun parse_IntegerCoordinates_AreConvertedToDouble() {
        val result = parseProfileSighting(document(latitude = 41L, longitude = -8))

        assertThat(result.latitude).isEqualTo(41.0)
        assertThat(result.longitude).isEqualTo(-8.0)
    }

    @Test
    fun parse_MissingCoordinates_AreNull() {
        val result = parseProfileSighting(document(latitude = null, longitude = null))

        assertThat(result.latitude).isNull()
        assertThat(result.longitude).isNull()
    }

    @Test
    fun parse_NonNumericCoordinates_AreNull() {
        val result = parseProfileSighting(document(latitude = "quarenta", longitude = true))

        assertThat(result.latitude).isNull()
        assertThat(result.longitude).isNull()
    }

    @Test
    fun parse_MissingTimestamp_IsNull() {
        val result = parseProfileSighting(document(createdAt = null))
        assertThat(result.createdAt).isNull()
    }
}