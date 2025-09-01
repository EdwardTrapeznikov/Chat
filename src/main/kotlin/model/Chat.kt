package ru.netology.chat.model

data class Chat(
    val id: Int,
    val participantIds: Set<Int>,
   ) {
    fun getOtherParticipantId(currentUserId: Int): Int? {
        return participantIds.find { it != currentUserId }
    }
}