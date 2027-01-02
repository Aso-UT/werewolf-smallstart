package werewolf.game

object RoleClaimPolicy {
    // 人狼や狂人を名乗れるのは人狼・狂人だけで、名乗れば正体の証明になってしまうため、騙れるのは村側の役職に限る
    private val FAKEABLE_ROLES = setOf(Role.SEER, Role.MEDIUM, Role.HUNTER)

    // COは一度だけ。偽物とわかるだけなので、騙り替えも認めない
    fun claimableRoles(role: Role, alreadyClaimed: Boolean): Set<Role> =
        if (alreadyClaimed) emptySet() else firstClaimableRoles(role)

    private fun firstClaimableRoles(role: Role): Set<Role> = when (role) {
        Role.VILLAGER -> emptySet()
        Role.SEER, Role.MEDIUM, Role.HUNTER -> setOf(role)
        Role.WEREWOLF, Role.MADMAN -> FAKEABLE_ROLES
    }
}
