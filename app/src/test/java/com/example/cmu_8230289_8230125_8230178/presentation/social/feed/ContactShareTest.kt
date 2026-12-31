package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import android.content.Context
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ContactShareTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = mock()
    }

    @Test
    fun buildSightingMessage_WithLocationName_UsesLocationString() {
        whenever(context.getString(eq(R.string.share_message_with_place), eq("Águia-real"), eq("Parque da Cidade")))
            .thenReturn("Vi um(a) Águia-real em Parque da Cidade!")

        val obs = Observation(
            id = "1",
            speciesName = "Águia-real",
            location = "Parque da Cidade",
            latitude = 41.15,
            longitude = -8.61
        )

        val message = buildSightingMessage(context, obs)
        assertThat(message).isEqualTo("Vi um(a) Águia-real em Parque da Cidade!")
    }

    @Test
    fun buildSightingMessage_WithCoordinatesOnly_FormatsCoordinates() {
        whenever(context.getString(eq(R.string.share_message_with_place), eq("Melro"), eq("41.1579, -8.6291")))
            .thenReturn("Vi um(a) Melro em 41.1579, -8.6291!")

        val obs = Observation(
            id = "2",
            speciesName = "Melro",
            location = "",
            latitude = 41.1579,
            longitude = -8.6291
        )

        val message = buildSightingMessage(context, obs)
        assertThat(message).isEqualTo("Vi um(a) Melro em 41.1579, -8.6291!")
    }

    @Test
    fun buildSightingMessage_WithoutPlaceOrCoords_UsesNoPlaceString() {
        whenever(context.getString(eq(R.string.share_message_no_place), eq("Pardal")))
            .thenReturn("Vi um(a) Pardal!")

        val obs = Observation(
            id = "3",
            speciesName = "Pardal",
            location = "",
            latitude = 0.0,
            longitude = 0.0
        )

        val message = buildSightingMessage(context, obs)
        assertThat(message).isEqualTo("Vi um(a) Pardal!")
    }
}
