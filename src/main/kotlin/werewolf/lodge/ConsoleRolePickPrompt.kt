package werewolf.lodge

import werewolf.game.Role
import werewolf.game.RolePick

class ConsoleRolePickPrompt : RolePickPrompt {
    override fun ask(roles: List<Role>): RolePick {
        showOptions(roles)
        while (true) {
            val pick = parse(readLine()?.trim().orEmpty(), roles)
            if (pick != null) return pick
            println("1〜${roles.size}の数字を入力するか、そのままEnterを押してください。")
        }
    }

    private fun showOptions(roles: List<Role>) {
        val options = roles.mapIndexed { i, role -> "${i + 1}: ${role.displayName}" }.joinToString("\n")
        println("あなたの役職を番号で選んでください（ランダムに決める場合はそのままEnter）\n$options")
    }

    // 無効な入力なら null を返す
    private fun parse(input: String, roles: List<Role>): RolePick? {
        if (input.isEmpty()) return RolePick.Random
        return input.toIntOrNull()?.let { roles.getOrNull(it - 1) }?.let { RolePick.Specified(it) }
    }
}
