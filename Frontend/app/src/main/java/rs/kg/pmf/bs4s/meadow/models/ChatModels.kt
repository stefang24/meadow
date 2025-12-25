package rs.kg.pmf.bs4s.meadow.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize


@Parcelize
data class ChatItem(
    val chatId: Long,
    val chatType: String, // "Private" ili "Group"
    val name: String,
    val imageUrl: String?,
    var lastMessage: String?,
    var lastMessageTime: String?,
    var unreadCount: Int = 0,
    val isOnline: Boolean? = null
) : Parcelable

@Parcelize
data class MessageItem(
    val messageId: Long,
    val chatId: Long,
    val senderId: Long,
    val senderName: String,
    val senderImage: String?,
    val content: String,
    val sentAt: String,
    val messageType: String,
    var isRead: Boolean = false
) : Parcelable

@Parcelize
data class UserItem(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val picture: String?,
    val city: String?,
    val studyLevel: String?,
    val isOnline: Boolean = false,
    var isSelected: Boolean = false
) : Parcelable {
    val fullName: String
        get() = "$firstName $lastName"
}