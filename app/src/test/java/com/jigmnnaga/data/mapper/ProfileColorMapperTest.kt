package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.AppointmentDetailDto
import com.jigmnnaga.data.remote.dto.AppointmentMemberDto
import com.jigmnnaga.data.remote.dto.InviteDetailDto
import com.jigmnnaga.data.remote.dto.InviteParticipantDto
import com.jigmnnaga.data.remote.dto.LocationVoteDto
import com.jigmnnaga.data.remote.dto.MemberScheduleDto
import com.jigmnnaga.data.remote.dto.ScheduleStatusDto
import com.jigmnnaga.data.remote.dto.ScheduleVoterDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileColorMapperTest {

    @Test
    fun appointmentDetailMemberKeepsProfileColor() {
        val detail = AppointmentDetailDto(
            appointmentId = 1,
            title = "약속",
            members = listOf(
                AppointmentMemberDto(memberId = 1, nickname = "선아", profileColor = "OLIVE"),
                AppointmentMemberDto(memberId = 2, nickname = "유정")
            )
        ).toDomain()

        assertEquals("OLIVE", detail.members[0].profileColor)
        assertNull(detail.members[1].profileColor)
    }

    @Test
    fun inviteParticipantKeepsProfileColor() {
        val invite = InviteDetailDto(
            appointmentId = 1,
            title = "약속",
            participants = listOf(
                InviteParticipantDto(memberId = 1, nickname = "선아", profileColor = "PEACH"),
                InviteParticipantDto(memberId = 2, nickname = "유정")
            )
        ).toDomain()

        assertEquals("PEACH", invite.participants[0].profileColor)
        assertNull(invite.participants[1].profileColor)
    }

    @Test
    fun scheduleStatusMembersAndVotersKeepProfileColor() {
        val status = ScheduleStatusDto(
            members = listOf(
                MemberScheduleDto(memberId = 1, nickname = "선아", profileColor = "MAUVE"),
                MemberScheduleDto(memberId = 2, nickname = "유정")
            ),
            locationVotes = listOf(
                LocationVoteDto(
                    locationId = 10,
                    voters = listOf(
                        ScheduleVoterDto(memberId = 1, nickname = "선아", profileColor = "LAVENDER"),
                        ScheduleVoterDto(memberId = 2, nickname = "유정")
                    )
                )
            )
        ).toDomain()

        assertEquals("MAUVE", status.members[0].profileColor)
        assertNull(status.members[1].profileColor)
        assertEquals("LAVENDER", status.locationVotes[0].voters[0].profileColor)
        assertNull(status.locationVotes[0].voters[1].profileColor)
    }
}
