package werewolf.game

class RoleDeck(private val roles: List<Role>) {
    val kinds: List<Role> = roles.distinct().sorted()

    // humanRole が null なら、人間の役職もランダムに決める
    fun deal(humanRole: Role?): RoleDeal {
        require(humanRole == null || humanRole in roles) { "$humanRole is not in the deck: $roles" }
        val human = humanRole ?: roles.random()
        // 同じ役職が複数あっても、除くのは人間に渡した1人分だけ
        return RoleDeal(human, (roles - human).shuffled())
    }
}

data class RoleDeal(val human: Role, val others: List<Role>)
