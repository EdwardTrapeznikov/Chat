package ru.netology.chat.service

import ru.netology.chat.model.Chat
import ru.netology.chat.model.Message
import ru.netology.chat.model.User
import java.time.LocalDateTime

class ChatService(private val currentUserId: Int) {

    private val users = mutableMapOf<Int, User>()
    private val chats = mutableMapOf<Int, Chat>()
    private val messages = mutableListOf<Message>()
    private var nextChatId = 1
    private var nextMessageId = 1

    fun addUser(user: User) {
        users[user.id] = user
    }

    fun getUser(id: Int): User? = users[id]


    fun createChat(participantId: Int): Int {
        val existingChat = chats.values.find { chat ->
            chat.participantIds.contains(currentUserId) && chat.participantIds.contains(participantId)
        }

        return if (existingChat != null) {
            existingChat.id
        } else {
            val newChatId = nextChatId++
            val newChat = Chat(
                id = newChatId,
                participantIds = setOf(currentUserId, participantId)
            )
            chats[newChatId] = newChat
            newChatId
        }
    }


    fun deleteChat(chatId: Int) {
        val chat = chats[chatId] ?: return
        chats.remove(chatId)
        messages.replaceAll { msg ->
            if (msg.chatId == chatId) msg.copy(isDeleted = true) else msg
        }
    }


    fun getChats(): List<Chat> {
        return chats.values.filter { chat -> chat.participantIds.contains(currentUserId) }
    }

    fun getUnreadChatsCount(): Int {
        return getChats().count { chat ->
            messages.any { message ->
                message.chatId == chat.id &&
                        !message.isDeleted &&
                        message.senderId != currentUserId
            }
        }
    }


    fun getLastMessagesFromChats(): List<String> {
        return getChats().map { chat ->
            val lastMessage = messages
                .filter { it.chatId == chat.id && !it.isDeleted }
                .maxByOrNull { it.timestamp }

            if (lastMessage != null) {
                val senderName = users[lastMessage.senderId]?.name ?: "Неизвестный"
                "$senderName: ${lastMessage.text}"
            } else {
                "нет сообщений"
            }
        }
    }


    fun sendMessage(chatId: Int, text: String): Message {
        val chat = chats[chatId] ?: throw IllegalArgumentException("Чат с ID $chatId не найден")

        if (!chat.participantIds.contains(currentUserId)) {
            throw IllegalAccessException("Пользователь не является участником чата")
        }

        val newMessage = Message(
            id = nextMessageId++,
            chatId = chatId,
            senderId = currentUserId,
            text = text
        )
        messages.add(newMessage)
        return newMessage
    }


    fun getMessages(chatId: Int, count: Int): List<Message> {
        val chat = chats[chatId] ?: throw IllegalArgumentException("Чат с ID $chatId не найден")
        if (!chat.participantIds.contains(currentUserId)) {
            throw IllegalAccessException("Пользователь не является участником чата")
        }

        return messages
            .filter { it.chatId == chatId && !it.isDeleted }
            .sortedBy { it.timestamp }
            .takeLast(count)
    }


    fun editMessage(messageId: Int, newText: String) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index != -1) {
            // Проверяем, что сообщение принадлежит чату, в котором пользователь участник
            val messageChatId = messages[index].chatId
            val chat = chats[messageChatId]
            if (chat != null && chat.participantIds.contains(currentUserId)) {
                messages[index] = messages[index].copy(text = newText)
            } else {
                throw IllegalAccessException("Нет доступа к сообщению")
            }
        }
    }


    fun deleteMessage(messageId: Int) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index != -1) {
            val messageChatId = messages[index].chatId
            val chat = chats[messageChatId]
            if (chat != null && chat.participantIds.contains(currentUserId)) {
                messages[index] = messages[index].copy(isDeleted = true)
            } else {
                throw IllegalAccessException("Нет доступа к сообщению")
            }
        }
    }

    fun sendMessageToUser(participantId: Int, text: String): Message {

        val chatId = this.createChat(participantId)
        val chat = chats[chatId]!!

        val newMessage = Message(
            id = nextMessageId++,
            chatId = chatId,
            senderId = currentUserId,
            text = text
        )
        messages.add(newMessage)
        return newMessage
    }

    fun getAllMessages() = messages.toList()
    fun getAllChats() = chats.toMap()
}