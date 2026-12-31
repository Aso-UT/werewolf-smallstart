package werewolf.lodge

import werewolf.game.Role

class ConsoleRoleWish : RoleWish {
    override fun among(roles: List<Role>): Role? {
        val options = roles.mapIndexed { i, role -> "${i + 1}: ${role.displayName}" }.joinToString("\n")
        println("あなたの役職を番号で選んでください（ランダムに決める場合はそのままEnter）\n$options")
        while (true) {
            val answer = readLine()?.trim().orEmpty()
            if (answer.isEmpty()) return null
            answer.toIntOrNull()?.let { roles.getOrNull(it - 1) }?.let { return it }
            println("1〜${roles.size}の数字を入力するか、そのままEnterを押してください。")
        }
    }
}
