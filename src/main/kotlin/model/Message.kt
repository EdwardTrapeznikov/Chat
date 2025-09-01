package ru.netology.chat.model

import java.time.LocalDateTime

data class Message(
    val id: Int,
    val chatId: Int,
    val senderId: Int,
    val text: String,
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val isDeleted: Boolean = false
)