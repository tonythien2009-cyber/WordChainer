package com.example.wordchain

class Player(val name: String, val isBot: Boolean) {
    var words = 0
    var mistakes = 0
    var out = false
}

enum class Phase { PICK, TYPE }

object Game {
    val players = mutableListOf<Player>()
    var maxMistakes = 3
    var online = false
    var current = 0            // người đang có lượt (đang chọn chữ hoặc đang viết)
    var pendingTyper = 0       // người sẽ viết sau khi chữ được chọn
    var phase = Phase.TYPE
    var offered: List<Char> = emptyList()
    var requiredLetter: Char? = null
    var lastWord: String? = null
    val used = HashSet<String>()
    val history = mutableListOf<String>()
    var finished = false
    var message = ""

    fun start(list: List<Player>, limit: Int, onlineMode: Boolean) {
        players.clear()
        players.addAll(list)
        maxMistakes = limit
        online = onlineMode
        used.clear()
        history.clear()
        lastWord = null
        requiredLetter = null
        finished = false
        message = ""
        current = players.indices.random()
        pendingTyper = current
        offered = randomLetters()
        phase = Phase.PICK
        history.add("${players[current].name} được chọn ngẫu nhiên để mở đầu.")
    }

    fun randomLetters(): List<Char> = "bcdefghilmnoprstwa".toList().shuffled().take(4)

    fun activePlayer(): Player = players[current]

    fun alive(): List<Int> = players.indices.filter { !players[it].out }

    private fun nextAlive(from: Int): Int {
        var i = from
        repeat(players.size) {
            i = (i + 1) % players.size
            if (!players[i].out) return i
        }
        return from
    }

    // Người đang có lượt chọn một trong 4 chữ, rồi người được chỉ định sẽ viết
    fun chooseLetter(c: Char) {
        if (phase != Phase.PICK) return
        requiredLetter = c
        current = pendingTyper
        phase = Phase.TYPE
        history.add("${players[current].name} viết từ bắt đầu bằng \"${c.uppercaseChar()}\".")
    }

    // Kiểm tra luật (chưa kiểm tra từ điển). Trả về lỗi, hoặc null nếu đạt.
    fun ruleError(raw: String): String? {
        val w = raw.trim().lowercase()
        if (w.contains(' ')) return "không được có dấu cách"
        if (!Regex("[a-z]{2,}").matches(w)) return "chỉ nhập chữ cái tiếng Anh, tối thiểu 2 chữ"
        if (used.contains(w)) return "\"$w\" đã được dùng"
        val req = requiredLetter
        if (req != null && w.first() != req) return "phải bắt đầu bằng \"${req.uppercaseChar()}\""
        return null
    }

    fun accept(raw: String) {
        val w = raw.trim().lowercase()
        val p = players[current]
        p.words++
        used.add(w)
        lastWord = w
        requiredLetter = w.last()
        history.add("${p.name}: $w")
        if (alive().size <= 1) {
            finished = true
            return
        }
        current = nextAlive(current)
        phase = Phase.TYPE
    }

    fun reject(reason: String) {
        val p = players[current]
        p.mistakes++
        if (p.mistakes > maxMistakes) p.out = true
        history.add("${p.name} sai ($reason)" + (if (p.out) " - bị loại" else ""))
        if (alive().size <= 1) {
            finished = true
            return
        }
        // Người vừa sai chọn chữ cho người kế tiếp (nếu người sai đã bị loại thì người kế tiếp còn lại chọn)
        val chooser = if (!p.out) current else nextAlive(current)
        pendingTyper = nextAlive(chooser)
        current = chooser
        offered = randomLetters()
        phase = Phase.PICK
        history.add("${players[chooser].name} chọn chữ cho ${players[pendingTyper].name}.")
    }
}
