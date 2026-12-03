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

/** Reject excess fractional digits, including paste and insertion in the middle.
 * Keep deletion available so existing values can always be corrected. */
internal fun EditText.limitCurrencyDecimals(format: () -> CurrencyFormat) {
    filters = filters + android.text.InputFilter { source, start, end, dest, dstart, dend ->
        if (start == end) return@InputFilter null
        val currency = format()
        val candidate = dest.substring(0, dstart) + source.subSequence(start, end) + dest.substring(dend)
        val number = candidate.replace(currency.symbol, "").trim()
        val separator = currency.decimalSeparator
        val decimalIndex = number.indexOf(separator)
        val invalid = decimalIndex >= 0 && (currency.fractionDigits == 0 ||
            number.indexOf(separator, decimalIndex + 1) >= 0 ||
            number.substring(decimalIndex + 1).count { it in '0'..'9' } > currency.fractionDigits)
        val normalized = number.replace(currency.groupingSeparator.toString(), "")
            .replace(separator, '.')
        val overflow = normalized.toDoubleOrNull()?.isFinite() == false
        if (invalid || overflow) dest.subSequence(dstart, dend) else null
    }
}

/** Accept the manually chosen currency's separators, independent of device locale.
 * Keep the decimal keyboard, while allowing formatted paste and custom symbols. */
internal fun EditText.acceptCurrencyCharacters(currency: CurrencyFormat) {
    val grouping = if (currency.groupingSeparator == '\u0000') "" else currency.groupingSeparator.toString()
    val accepted = "0123456789 " + currency.symbol + currency.decimalSeparator + grouping
    keyListener = android.text.method.DigitsKeyListener.getInstance(accepted.toSet().joinToString(""))
    setRawInputType(android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
}
