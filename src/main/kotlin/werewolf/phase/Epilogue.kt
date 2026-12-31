package werewolf.phase

import werewolf.game.AllPlayers
import werewolf.game.GameEvent
import werewolf.game.GameOverSignal
import werewolf.game.GameRecap
import werewolf.game.Oracle
import werewolf.game.PlayerManager
import werewolf.log.GameLog
import werewolf.view.EpilogueText

class Epilogue(
    private val playerManager: PlayerManager,
    private val oracle: Oracle,
    private val signal: GameOverSignal,
    private val gameLog: GameLog,
) {
    fun perform() {
        when (signal) {
            is GameOverSignal.Completed -> {
                GameEvent.GameOver.send(signal.winningSide, AllPlayers(playerManager))
                oracle.revealAllRoles(playerManager)
                playerManager.allPlayers.forEach { GameEvent.GameResult.send(signal.winningSide, oracle.isWinner(it, signal.winningSide), it) }
            }
            is GameOverSignal.Aborted -> oracle.revealAllRoles(playerManager)
        }
        playerManager.allPlayers.forEach { it.wrapUp(signal) }
        showRecap()
    }

    private fun showRecap() {
        val recap = GameRecap(playerManager, signal)
        val chronicles = recap.chronicles()
        val metadataTotals = recap.metadataTotals()
        gameLog.save(EpilogueText(chronicles, metadataTotals))
        playerManager.allPlayers.forEach { it.watchEpilogue(chronicles, metadataTotals) }
    }
}
