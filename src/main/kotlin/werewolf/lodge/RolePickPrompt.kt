package werewolf.lodge

import werewolf.game.Role
import werewolf.game.RolePick

fun interface RolePickPrompt {
    fun ask(roles: List<Role>): RolePick
}
