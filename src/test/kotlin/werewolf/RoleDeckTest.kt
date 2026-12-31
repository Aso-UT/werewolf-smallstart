package werewolf

import werewolf.game.Role
import werewolf.game.RoleDeal
import werewolf.game.RoleDeck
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
        assertSameComposition(deck.deal())
    }
}
