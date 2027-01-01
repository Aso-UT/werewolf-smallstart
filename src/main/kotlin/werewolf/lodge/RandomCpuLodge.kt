package werewolf.lodge

import werewolf.game.Role
import werewolf.cpu.RandomCpuPlayer

class RandomCpuLodge(humanConnection: HumanConnection, rolePickPrompt: RolePickPrompt) : CpuLodge(humanConnection, rolePickPrompt) {
    override fun createCpuPlayer(role: Role, name: String) = RandomCpuPlayer(role, name)
}
