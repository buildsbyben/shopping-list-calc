package io.github.buildsbyben.shoppinglistcalc

import android.widget.EditText

/** Decorate only; retain incomplete decimals and the numeric caret while typing. */
internal fun EditText.showCurrencyWhileEditing(format: () -> CurrencyFormat) {
    val input = this
    var decoratingBudget = false
    this.addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(value: android.text.Editable?) {
            if (decoratingBudget || value == null) return
            val raw = value.toString()
            val symbol = format().symbol
            val number = if (symbol.isEmpty()) raw else raw.replace(symbol, "")
            val decorated = if (number.isBlank()) "" else if (format().symbolAfter) number + symbol else symbol + number
            if (raw == decorated) return
            val caret = input.selectionStart.coerceAtLeast(0)
            val numericCaret = if (symbol.isEmpty()) caret else raw.take(caret).replace(symbol, "").length
            decoratingBudget = true
            value.replace(0, value.length, decorated)
            val offset = if (format().symbolAfter || decorated.isEmpty()) 0 else symbol.length
            input.setSelection((numericCaret + offset).coerceIn(0, decorated.length))
            decoratingBudget = false
        }
    })
}
