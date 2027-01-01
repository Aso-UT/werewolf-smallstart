package werewolf.lodge

import werewolf.game.Role
import werewolf.cpu.HonestCpuPlayer

class HonestCpuLodge(humanConnection: HumanConnection, rolePickPrompt: RolePickPrompt) : CpuLodge(humanConnection, rolePickPrompt) {
    override fun createCpuPlayer(role: Role, name: String) = HonestCpuPlayer(role, name)
}
