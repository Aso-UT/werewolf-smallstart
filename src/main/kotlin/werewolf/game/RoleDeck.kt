package werewolf.game

class RoleDeck(private val roles: List<Role>) {
    fun deal(): RoleDeal {
        val human = roles.random()
        // 同じ役職が複数あっても、除くのは人間に渡した1人分だけ
        return RoleDeal(human, (roles - human).shuffled())
    }
}

data class RoleDeal(val human: Role, val others: List<Role>)
