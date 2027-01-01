package werewolf

import werewolf.game.Role
import werewolf.game.RoleDeal
import werewolf.game.RoleDeck
import werewolf.game.RolePick
import kotlin.test.Test
import kotlin.test.assertEquals

class RoleDeckTest {
    private val roles = listOf(Role.SEER, Role.VILLAGER, Role.WEREWOLF, Role.WEREWOLF)
    private val deck = RoleDeck(roles)

    private fun assertSameComposition(deal: RoleDeal) {
        assertEquals(roles.sorted(), (deal.others + deal.human).sorted())
    }

    @Test
    fun `dealing at random keeps the number of players in each role`() {
        assertSameComposition(deck.deal(RolePick.Random))
    }

    @Test
    fun `human gets the chosen role and the number of players in each role is kept`() {
        val deal = deck.deal(RolePick.Specified(Role.WEREWOLF))
        assertEquals(Role.WEREWOLF, deal.human)
        assertSameComposition(deal)
    }

    @Test
    fun `kinds lists a role held by several players only once`() {
        assertEquals(setOf(Role.SEER, Role.VILLAGER, Role.WEREWOLF), deck.kinds.toSet())
        assertEquals(3, deck.kinds.size)
    }
}
