package werewolf.lodge

import werewolf.game.Role
import werewolf.cpu.RoleAwareCpuPlayer

class RoleAwareCpuLodge(humanConnection: HumanConnection, rolePickPrompt: RolePickPrompt) : CpuLodge(humanConnection, rolePickPrompt) {
    override fun createCpuPlayer(role: Role, name: String) = RoleAwareCpuPlayer(role, name)
}
