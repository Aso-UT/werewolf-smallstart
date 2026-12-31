package werewolf.log

import werewolf.view.EpilogueText

// 終わったゲームの記録を、後から読み返せるように残す先
fun interface GameLog {
    fun save(epilogue: EpilogueText)
}
