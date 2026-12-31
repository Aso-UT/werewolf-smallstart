package werewolf.lodge

import werewolf.game.Role
import werewolf.cpu.HonestCpuPlayer

class HonestCpuLodge(humanConnection: HumanConnection, roleWish: RoleWish) : CpuLodge(humanConnection, roleWish) {
    override fun createCpuPlayer(role: Role, name: String) = HonestCpuPlayer(role, name)
}
