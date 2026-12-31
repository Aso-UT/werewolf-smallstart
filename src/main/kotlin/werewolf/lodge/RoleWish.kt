package werewolf.lodge

import werewolf.game.Role

interface RoleWish {
    // 希望がなければ null を返す
    fun among(roles: List<Role>): Role?
}
