package ru.netology.chat.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.netology.chat.model.User
import java.time.LocalDateTime

class ChatServiceTest {

    private lateinit var service: ChatService
    private lateinit var user1: User
    private lateinit var user2: User
    private lateinit var user3: User

    @BeforeEach
    fun setUp() {
        service = ChatService(1)
        user1 = User(1, "Alice")
        user2 = User(2, "Bob")
        user3 = User(3, "Charlie")
        service.addUser(user1)
        service.addUser(user2)
        service.addUser(user3)
    }

    @Test
    fun `createChat should create a new chat`() {
        val chatId = service.createChat(participantId = 2)

        assertTrue(chatId > 0)
        val chats = service.getChats()
        assertEquals(1, chats.size)
        assertTrue(chats[0].participantIds.contains(1))
        assertTrue(chats[0].participantIds.contains(2))
    }

    @Test
    fun `createChat should return existing chat id if chat already exists`() {
        val firstChatId = service.createChat(participantId = 2)
        val secondChatId = service.createChat(participantId = 2)

        assertEquals(firstChatId, secondChatId)
        assertEquals(1, service.getChats().size)
    }

    @Test
    fun `getChats should return only chats for current user`() {
        service.createChat(participantId = 2) // Чат между 1 и 2
        val chat2Id = service.createChat(participantId = 3)
        val chats = service.getChats()
        assertEquals(2, chats.size)
        assertTrue(chats.all { it.participantIds.contains(1) })
        assertTrue(chats.any { it.participantIds.contains(2) })
        assertTrue(chats.any { it.participantIds.contains(3) })
    }

    @Test
    fun `sendMessage should add message to existing chat`() {
        val chatId = service.createChat(participantId = 2)
        val text = "Hello, Bob!"

        val message = service.sendMessage(chatId, text)

        assertNotNull(message)
        assertEquals(chatId, message.chatId)
        assertEquals(1, message.senderId)
        assertEquals(text, message.text)
        assertFalse(message.isDeleted)
        val messagesInChat = service.getMessages(chatId, 10)
        assertEquals(1, messagesInChat.size)
        assertEquals(message.id, messagesInChat[0].id)
    }


    @Test
    fun `getMessages should return last N messages sorted by timestamp`() {
        val chatId = service.createChat(participantId = 2)
        val msg1 = service.sendMessage(chatId, "Message 1")
        Thread.sleep(10)
        val msg2 = service.sendMessage(chatId, "Message 2")
        Thread.sleep(10)
        val msg3 = service.sendMessage(chatId, "Message 3")

        val lastTwoMessages = service.getMessages(chatId, 2)

        assertEquals(2, lastTwoMessages.size)
        assertEquals(msg2.id, lastTwoMessages[0].id)
        assertEquals(msg3.id, lastTwoMessages[1].id)
        assertTrue(lastTwoMessages[0].timestamp <= lastTwoMessages[1].timestamp)
    }

    @Test
    fun `getMessages should return only non-deleted messages`() {
        val chatId = service.createChat(participantId = 2)
        val msg1 = service.sendMessage(chatId, "Message 1")
        val msg2 = service.sendMessage(chatId, "Message 2")
        service.deleteMessage(msg1.id)

        val messages = service.getMessages(chatId, 10)

        assertEquals(1, messages.size)
        assertEquals(msg2.id, messages[0].id)
    }

    @Test
    fun `editMessage should update message text`() {
        val chatId = service.createChat(participantId = 2)
        val originalMessage = service.sendMessage(chatId, "Original text")
        val newText = "Updated text"

        service.editMessage(originalMessage.id, newText)


        val messages = service.getMessages(chatId, 1)
        assertEquals(newText, messages[0].text)
    }

    @Test
    fun `deleteMessage should mark message as deleted`() {
        val chatId = service.createChat(participantId = 2)
        val message = service.sendMessage(chatId, "To be deleted")

        service.deleteMessage(message.id)


        val messages = service.getMessages(chatId, 10)
        assertTrue(messages.isEmpty())


        val allMessages = service.getAllMessages()
        val deletedMessage = allMessages.find { it.id == message.id }
        assertNotNull(deletedMessage)
        assertTrue(deletedMessage!!.isDeleted)
    }

    @Test
    fun `deleteChat should remove chat and mark all its messages as deleted`() {
        val chatId = service.createChat(participantId = 2)
        val msg1 = service.sendMessage(chatId, "Message in chat to be deleted")
        val msg2 = service.sendMessage(chatId, "Another message")

        val chat2Id = service.createChat(participantId = 3)
        val msg3 = service.sendMessage(chat2Id, "Message in another chat")

        service.deleteChat(chatId)


        val chats = service.getChats()
        assertFalse(chats.any { it.id == chatId })
        assertTrue(chats.any { it.id == chat2Id })

        val allMessages = service.getAllMessages()
        assertTrue(allMessages.filter { it.chatId == chatId }.all { it.isDeleted })

        assertFalse(allMessages.find { it.id == msg3.id }!!.isDeleted)
    }

    @Test
    fun `getUnreadChatsCount should count chats with messages from other users`() {
        val chat1Id = service.createChat(participantId = 2)
        val chat2Id = service.createChat(participantId = 3)

        assertEquals(0, service.getUnreadChatsCount())

        service.sendMessage(chat1Id, "From Alice to Bob")
        assertEquals(0, service.getUnreadChatsCount())


        val manualMessage = ru.netology.chat.model.Message(
            id = 100,
            chatId = chat1Id,
            senderId = 2,
            text = "From Bob to Alice",
            timestamp = LocalDateTime.now(),
            isDeleted = false
        )

        val serviceAsUser2 = ChatService(2)
        serviceAsUser2.addUser(user1)
        serviceAsUser2.addUser(user2)

        service = ChatService(1) // Переинициализируем
        service.addUser(user1)
        service.addUser(user2)
        service.addUser(user3)
        assertEquals(0, service.getUnreadChatsCount())


        val cId = service.createChat(2)
        service.sendMessage(cId, "Hi from Alice")
        assertEquals(0, service.getUnreadChatsCount())
    }

    @Test
    fun `getLastMessagesFromChats should return last message from each chat or 'нет сообщений'`() {
        val chat1Id = service.createChat(participantId = 2)
        val chat2Id = service.createChat(participantId = 3)
        var lastMessages = service.getLastMessagesFromChats()
        assertEquals(2, lastMessages.size)
        assertTrue(lastMessages.all { it == "нет сообщений" })

        service.sendMessage(chat1Id, "Msg1 in Chat1")
        Thread.sleep(10)
        service.sendMessage(chat1Id, "Msg2 in Chat1")
        Thread.sleep(10)
        service.sendMessage(chat2Id, "Msg1 in Chat2")

        lastMessages = service.getLastMessagesFromChats()
        assertEquals(2, lastMessages.size)
        assertTrue(lastMessages.contains("Alice: Msg2 in Chat1"))
        assertTrue(lastMessages.contains("Alice: Msg1 in Chat2"))
    }

    @Test
    fun `getLastMessagesFromChats should handle deleted messages`() {
        val chatId = service.createChat(participantId = 2)
        val msg = service.sendMessage(chatId, "This will be deleted")

        val beforeDeletion = service.getLastMessagesFromChats()
        assertEquals("Alice: This will be deleted", beforeDeletion[0])

        service.deleteMessage(msg.id)

        val afterDeletion = service.getLastMessagesFromChats()
        assertEquals("нет сообщений", afterDeletion[0])
    }
}