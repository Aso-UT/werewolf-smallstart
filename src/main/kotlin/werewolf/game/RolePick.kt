package werewolf.game

sealed class RolePick {
    abstract fun from(roles: List<Role>): Role

    class Specified(private val role: Role) : RolePick() {
        override fun from(roles: List<Role>): Role {
            require(role in roles) { "$role is not in the deck: $roles" }
            return role
        }
    }

    object Random : RolePick() {
        override fun from(roles: List<Role>): Role = roles.random()
    }
}
