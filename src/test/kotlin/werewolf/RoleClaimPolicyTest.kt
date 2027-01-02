package werewolf

import werewolf.game.Role
import werewolf.game.RoleClaimPolicy

import kotlin.test.Test
import kotlin.test.assertEquals

class RoleClaimPolicyTest {

    @Test
    fun `villager can never claim any role`() {
        assertEquals(emptySet(), RoleClaimPolicy.claimableRoles(Role.VILLAGER, alreadyClaimed = false))
    }

    @Test
    fun `seer medium hunter can claim only own role`() {
        assertEquals(setOf(Role.SEER), RoleClaimPolicy.claimableRoles(Role.SEER, alreadyClaimed = false))
        assertEquals(setOf(Role.MEDIUM), RoleClaimPolicy.claimableRoles(Role.MEDIUM, alreadyClaimed = false))
        assertEquals(setOf(Role.HUNTER), RoleClaimPolicy.claimableRoles(Role.HUNTER, alreadyClaimed = false))
    }

    @Test
    fun `werewolf and madman can claim only seer medium or hunter`() {
        val expected = setOf(Role.SEER, Role.MEDIUM, Role.HUNTER)
        assertEquals(expected, RoleClaimPolicy.claimableRoles(Role.WEREWOLF, alreadyClaimed = false))
        assertEquals(expected, RoleClaimPolicy.claimableRoles(Role.MADMAN, alreadyClaimed = false))
    }

    @Test
    fun `no one can claim again once already claimed`() {
        Role.entries.forEach { role ->
            assertEquals(emptySet(), RoleClaimPolicy.claimableRoles(role, alreadyClaimed = true))
        }
    }
}
