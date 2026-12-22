package no.nav.klage.notifications.service

import no.nav.klage.kodeverk.Type
import no.nav.klage.kodeverk.ytelse.Ytelse
import no.nav.klage.notifications.domain.NotificationType
import no.nav.klage.notifications.dto.CreateLostAccessNotificationRequest
import no.nav.klage.notifications.dto.CreateMeldingNotificationEvent
import no.nav.klage.notifications.dto.CreateNotificationEvent
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.time.LocalDateTime
import java.util.UUID

/**
 * DLQ messages are stored with this mapper and read back when reprocessed,
 * so rows written by earlier versions must still be readable.
 */
class DeadLetterQueueJsonTest {
    private val mapper = jacksonObjectMapper()

    private val event =
        CreateMeldingNotificationEvent(
            type = NotificationType.MELDING,
            message = "melding",
            recipientNavIdent = "Z999991",
            actorNavIdent = "Z999992",
            actorNavn = "Test Testesen",
            sourceCreatedAt = LocalDateTime.of(2024, 1, 2, 3, 4, 5, 123_456_789),
            meldingId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            behandlingId = UUID.fromString("00000000-0000-0000-0000-000000000002"),
            behandlingType = Type.KLAGE,
            saksnummer = "saksnummer",
            ytelse = Ytelse.OMS_OMP,
        )

    @Test
    fun `writes DLQ message value`() {
        assertThat(mapper.writeValueAsString(event)).isEqualTo(
            """{"type":"MELDING","type":"MELDING","message":"melding","recipientNavIdent":"Z999991","actorNavIdent":"Z999992",""" +
                """"actorNavn":"Test Testesen","sourceCreatedAt":"2024-01-02T03:04:05.123456789",""" +
                """"meldingId":"00000000-0000-0000-0000-000000000001","behandlingId":"00000000-0000-0000-0000-000000000002",""" +
                """"behandlingType":"KLAGE","saksnummer":"saksnummer","ytelse":"OMS_OMP"}""",
        )
    }

    @Test
    fun `reads DLQ message value written by this mapper`() {
        assertThat(mapper.readValue(mapper.writeValueAsString(event), CreateNotificationEvent::class.java)).isEqualTo(event)
    }

    @Test
    fun `reads DLQ message value with ISO date-time and unknown property`() {
        val json =
            """{"type":"LOST_ACCESS","message":"melding","recipientNavIdent":"Z999991","actorNavIdent":"Z999992",""" +
                """"actorNavn":"Test Testesen","sourceCreatedAt":"2024-01-02T03:04:05",""" +
                """"behandlingId":"00000000-0000-0000-0000-000000000002",""" +
                """"behandlingType":"KLAGE","saksnummer":"saksnummer","ytelse":"OMS_OMP","ukjent":"x"}"""

        assertThat(mapper.readValue(json, CreateNotificationEvent::class.java)).isEqualTo(
            CreateLostAccessNotificationRequest(
                type = NotificationType.LOST_ACCESS,
                message = "melding",
                recipientNavIdent = "Z999991",
                actorNavIdent = "Z999992",
                actorNavn = "Test Testesen",
                sourceCreatedAt = LocalDateTime.of(2024, 1, 2, 3, 4, 5),
                behandlingId = UUID.fromString("00000000-0000-0000-0000-000000000002"),
                behandlingType = Type.KLAGE,
                saksnummer = "saksnummer",
                ytelse = Ytelse.OMS_OMP,
            ),
        )
    }
}
