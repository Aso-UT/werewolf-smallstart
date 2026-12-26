package werewolf

import werewolf.game.*

open class ReceivingPlayer(role: Role, name: String) : NothingPlayer(role, name) {
    override fun onReceive(event: GameEvent) { /* accepts and ignores events broadcast to all players */ }
    override fun wrapUp(signal: GameOverSignal) { /* records everything as it acts */ }
}
