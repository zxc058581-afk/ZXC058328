package com.qindialer.app.data

data class GroupedCallLogItem(
    val latest: CallLogItem,
    val count: Int,
    val allIds: List<Long>
)

fun List<CallLogItem>.groupConsecutiveCalls(): List<GroupedCallLogItem> {
    if (isEmpty()) return emptyList()
    val grouped = mutableListOf<GroupedCallLogItem>()

    var anchor = first()
    var ids = mutableListOf(anchor.id)

    for (i in 1 until size) {
        val current = this[i]
        val samePeer = ContactsRepository.normalizePhone(current.number) ==
            ContactsRepository.normalizePhone(anchor.number)
        val sameDirection = current.direction == anchor.direction

        if (samePeer && sameDirection && anchor.number.isNotBlank()) {
            ids.add(current.id)
        } else {
            grouped.add(GroupedCallLogItem(latest = anchor, count = ids.size, allIds = ids))
            anchor = current
            ids = mutableListOf(current.id)
        }
    }
    grouped.add(GroupedCallLogItem(latest = anchor, count = ids.size, allIds = ids))
    return grouped
}