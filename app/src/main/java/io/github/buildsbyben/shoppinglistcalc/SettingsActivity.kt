package io.github.buildsbyben.shoppinglistcalc

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.text.Spannable
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

class SettingsActivity : LocalizedActivity() {
    private var appearance = Appearance()
    private var pendingAppearance = Appearance()
    private val palette get() = appearance.palette
    private val bg get() = palette.background
    private val text get() = palette.text
    private val muted get() = palette.muted
    private lateinit var store: ShoppingListStore
    private lateinit var rows: LinearLayout
    private lateinit var customFormat: LinearLayout
    private lateinit var symbol: EditText
    private lateinit var decimal: EditText
    private lateinit var grouping: EditText
    private lateinit var digits: EditText
    private lateinit var taxInput: EditText
    private lateinit var budgetInput: EditText
    private lateinit var symbolPosition: RadioGroup
    private lateinit var currencyChoices: RadioGroup
    private lateinit var priceChoices: RadioGroup
    private lateinit var flowChoices: RadioGroup
    private lateinit var weightChoices: RadioGroup
    private lateinit var budgetFormat: CurrencyFormat

    public override fun onCreate(state: Bundle?) {
        appearance = Appearance.read(getSharedPreferences(PREFS, MODE_PRIVATE))
        pendingAppearance = appearance
        prepareAppearance(appearance)
        super.onCreate(state)
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        getWindow().setStatusBarColor(bg)
        getWindow().setNavigationBarColor(bg)
        store = ShoppingListStore(getSharedPreferences(PREFS, MODE_PRIVATE))
        render()
        state?.getBundle("settings_draft")?.let { restoreDraft(it) }
        pageEntry = state?.getBundle("page_entry")
        showPage(state?.getString("settings_page")?.takeIf { pages.containsKey(it) } ?: "root")
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT) { goBack() }
        }
        applyAppearanceBars(appearance)
        state?.let { saved -> pageScroll.post { pageScroll.scrollTo(0, saved.getInt("settings_scroll")) } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBundle("settings_draft", captureDraft())
        outState.putString("settings_page", currentPage)
        outState.putInt("settings_scroll", pageScroll.scrollY)
        pageEntry?.let { outState.putBundle("page_entry", it) }
        super.onSaveInstanceState(outState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyAppearanceBars(appearance)
    }

    private val pages = linkedMapOf<String, LinearLayout>()
    private var currentPage = "root"
    private var pageEntry: Bundle? = null
    private var restoringDraft = false
    private lateinit var pageScroll: ScrollView
    private lateinit var pageTitle: TextView
    private lateinit var backButton: Button
    private lateinit var saveButton: Button
    private lateinit var appearanceEditor: AppearanceEditor

    private fun render() {
        val screen = column().apply { setBackgroundColor(bg) }
        val header = column().apply { setPadding(dp(16), dp(8), dp(16), dp(8)) }
        val navigationRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        backButton = button(getString(R.string.back_to_list)).apply {
            isAllCaps = false
            textSize = 13f
            minWidth = 0
            minimumWidth = 0
            setPadding(0, 0, dp(4), 0)
            setOnClickListener { goBack() }
        }
        navigationRow.addView(backButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        saveButton = compactSaveButton(getString(R.string.save)).apply { setOnClickListener { saveCurrentPage() } }
        navigationRow.addView(saveButton)
        header.addView(navigationRow)
        pageTitle = label(getString(R.string.settings_title), 26, text, true)
        header.addView(pageTitle)
        screen.addView(header)
        pageScroll = ScrollView(this).apply { setBackgroundColor(bg) }
        screen.addView(pageScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        fun page(id: String, content: () -> Unit) {
            rows = column().apply { setPadding(dp(16), dp(8), dp(16), dp(28)) }
            pages[id] = rows
            content()
        }
        page("root") {
            val budgetHeading = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, dp(7))
            }
            budgetHeading.addView(label(getString(R.string.budget_tax_section), 16, text, true), LinearLayout.LayoutParams(0, -2, 1f))
            budgetHeading.addView(compactSaveButton(getString(R.string.save_budget_and_tax)).apply {
                setOnClickListener { saveCurrentPage() }
            })
            rows.addView(budgetHeading)
            addBudgetAndTaxSettings()
            section(getString(R.string.settings_preferences))
            menuItem(getString(R.string.money_section), getString(R.string.money_section_summary)) { openPage("money") }
            menuItem(getString(R.string.entry_section), getString(R.string.entry_section_summary)) { openPage("entry") }
            menuItem(getString(R.string.appearance_section), getString(R.string.appearance_section_summary)) { openPage("appearance") }
            menuItem(getString(R.string.settings_language), getString(R.string.language_section_summary)) { showLanguagePicker() }
            menuItem(getString(R.string.about_section), getString(R.string.about_section_summary)) { openPage("about") }
        }
        page("money") { addCurrencySettings() }
        page("entry") {
            addEntrySettings()
            rows.addView(label(getString(R.string.settings_auto_save), 13, muted, false))
            listOf(priceChoices, flowChoices, weightChoices).forEach { group ->
                group.setOnCheckedChangeListener { _, _ ->
                    if (!restoringDraft) {
                        saveSection("entry")
                        if (currentPage == "entry") pageEntry = captureDraft()
                    }
                }
            }
        }
        page("appearance") {
            appearanceEditor = AppearanceEditor(this, pendingAppearance)
            rows.addView(appearanceEditor.view)
        }
        page("about") { addAboutSettings() }
        screen.setOnApplyWindowInsetsListener { _, insets ->
            header.setPadding(dp(16), dp(8) + insets.systemWindowInsetTop, dp(16), dp(8))
            screen.setPadding(0, 0, 0, insets.systemWindowInsetBottom)
            pageScroll.post {
                (currentFocus as? EditText)?.let { field ->
                    field.requestRectangleOnScreen(android.graphics.Rect(0, 0, field.width, field.height), false)
                }
            }
            insets
        }
        setContentView(screen)
        showPage("root")
    }

    private fun menuItem(title: String, summary: String? = null, onClick: () -> Unit) {
        val item = button("$title  ›").apply {
            isAllCaps = false
            textSize = 18f
            minHeight = dp(48)
            setOnClickListener { onClick() }
        }
        rows.addView(item)
        if (summary != null) {
            rows.addView(label(summary, 13, muted, false).apply { setPadding(dp(8), 0, dp(8), dp(12)) })
        }
    }

    private fun showLanguagePicker() {
        val tags = listOf(null) + AppLanguage.supportedTags
        val labels = tags.map { tag ->
            if (tag == null) {
                getString(R.string.language_system_default)
            } else {
                val locale = Locale.forLanguageTag(tag)
                locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
            }
        }.toTypedArray()
        val selected = tags.indexOf(AppLanguage.selectedTag(this))
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_language)
            .setSingleChoiceItems(labels, selected) { dialog, position ->
                dialog.dismiss()
                AppLanguage.select(this, tags[position])
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onPause() {
        if (::pageScroll.isInitialized) android.transition.TransitionManager.endTransitions(pageScroll)
        super.onPause()
    }

    private fun showPage(page: String, direction: Int = 0) {
        android.transition.TransitionManager.endTransitions(pageScroll)
        val outgoing = pageScroll.getChildAt(0)
        val incoming = pages.getValue(page)
        if (direction != 0 && outgoing != null && outgoing !== incoming && motionEnabled() && pageScroll.isLaidOut) {
            val transitions = android.transition.TransitionSet()
                .addTransition(android.transition.Slide(if (direction > 0) Gravity.LEFT else Gravity.RIGHT).addTarget(outgoing))
                .addTransition(android.transition.Slide(if (direction > 0) Gravity.RIGHT else Gravity.LEFT).addTarget(incoming))
                .setDuration(220)
            transitions.interpolator = android.view.animation.DecelerateInterpolator()
            android.transition.TransitionManager.beginDelayedTransition(pageScroll, transitions)
        }
        currentPage = page
        pageScroll.removeAllViews()
        pageScroll.addView(pages.getValue(page))
        pageScroll.scrollTo(0, 0)
        pageTitle.textSize = if(page == "root") 26f else 22f
        pageTitle.setText(when (page) {
            "money" -> R.string.money_section
            "entry" -> R.string.entry_section
            "appearance" -> R.string.appearance_section
            "about" -> R.string.about_section
            else -> R.string.settings_title
        })
        backButton.setText(if (page == "root") R.string.back_to_list else R.string.back_to_settings)
        updateSaveButton()
        currentFocus?.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(pageScroll.windowToken, 0)
    }

    private fun updateSaveButton() {
        saveButton.visibility = if (currentPage == "appearance" ||
            (currentPage == "money" && selectedIndex(currencyChoices) == 4)) View.VISIBLE else View.GONE
        saveButton.setText(if (currentPage == "money") R.string.save_format else R.string.save_appearance)
    }

    private fun openPage(page: String) {
        pageEntry = captureDraft()
        showPage(page, 1)
    }

    private fun goBack() {
        if(currentPage == "root") { finish(); return }
        pageEntry?.let { restoreDraft(it) }
        pageEntry = null
        showPage("root", -1)
    }

    @Deprecated("Handled by the platform back dispatcher on Android 13+")
    override fun onBackPressed() = goBack()

    private fun saveCurrentPage() {
        if (!saveSection(currentPage)) return
        // A save establishes the new Back/cancel baseline, without leaving this page.
        pageEntry = if (currentPage == "root") null else captureDraft()
        if (currentPage == "appearance" && appearance != pendingAppearance) recreate()
    }

    private fun addEntrySettings() {
        section(getString(R.string.price_entry_section))
        priceChoices = radios()
        val quickCents = store.quickCentsEntry()

        priceChoices.let { safeChoices ->
            addRadio(
                safeChoices,
                getString(R.string.direct_amount_entry),
                getString(R.string.direct_amount_summary),
                !quickCents
            )
            addRadio(
                safeChoices,
                getString(R.string.quick_cents_entry),
                getString(R.string.quick_cents_summary),
                quickCents
            )
            rows.addView(priceChoices)
        }

        section(getString(R.string.new_item_focus_section))
        flowChoices = radios()
        val quickEntry = store.quickEntry()

        flowChoices.let { safeChoices ->
            addRadio(
                group = safeChoices,
                title = getString(R.string.name_first),
                summary = getString(R.string.name_first_summary),
                checked = !quickEntry
            )
            addRadio(
                safeChoices,
                getString(R.string.price_first),
                getString(R.string.price_first_summary),
                quickEntry
            )
            rows.addView(flowChoices)
        }

        section(getString(R.string.weight_unit_section))
        weightChoices = radios()

        weightChoices.let { safeChoice ->
            addRadio(
                safeChoice,
                getString(R.string.pounds),
                getString(R.string.pounds_summary),
                "lb" == store.weightUnit()
            )
            addRadio(
                safeChoice,
                getString(R.string.kilograms),
                getString(R.string.kilograms_summary),
                "kg" == store.weightUnit()
            )
            addRadio(
                safeChoice,
                getString(R.string.ounces),
                getString(R.string.ounces_summary),
                "oz" == store.weightUnit()
            )
            addRadio(
                safeChoice,
                getString(R.string.grams),
                getString(R.string.grams_summary),
                "g" == store.weightUnit()
            )
            rows.addView(weightChoices)
        }

    }

    private fun addAboutSettings() {
        val about = card()
        about.addView(label(getString(R.string.app_title), 17, text, true))
        val version = label(getString(R.string.version, appVersion().orEmpty()), 13, muted, false)
        version.setPadding(0, dp(3), 0, dp(9))
        about.addView(version)

        val github = button(getString(R.string.github_repository))
        github.setOnClickListener { openUrl("https://github.com/buildsbyben/shopping-list-calc") }
        about.addView(github)

        val issues = button(getString(R.string.report_issue))
        issues.setOnClickListener { openUrl("https://github.com/buildsbyben/shopping-list-calc/issues") }
        about.addView(issues, top(8))

        val fdroid = button(getString(R.string.fdroid_updates))
        fdroid.setOnClickListener { openUrl("https://f-droid.org/packages/io.github.buildsbyben.shoppinglistcalc/") }
        about.addView(fdroid, top(8))
        rows.addView(about)

    }

    private fun addBudgetAndTaxSettings() {
        val settingsCard = card()
        val fields = LinearLayout(this)
        fields.orientation = LinearLayout.HORIZONTAL

        val taxField = column()
        taxField.addView(label(getString(R.string.tax_rate), 16, text, true))
        taxInput = input("", trimNumber(store.taxRate()), true)
        taxField.addView(taxInput, top(5))

        val format = store.currencyFormat()
        budgetFormat = format
        val budget = store.budget()

        val budgetField = column()
        budgetField.addView(label(getString(R.string.budget), 16, text, true))

        val budgetText = if (budget == 0.0) "" else formatBudget(budget, format)
        budgetInput = input("", budgetText, false)
        // Request a decimal keyboard without filtering formatted currency text.
        // setInputType would install a digits-only listener and strip symbols/separators.
        budgetInput.setRawInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        budgetInput.showCurrencyWhileEditing { budgetFormat }
        budgetField.addView(budgetInput, top(5))

        val taxParams = LinearLayout.LayoutParams(0, -2, 1f)
        val budgetParams = LinearLayout.LayoutParams(0, -2, 1f)
        budgetParams.leftMargin = dp(10)

        fields.addView(taxField, taxParams)
        fields.addView(budgetField, budgetParams)
        settingsCard.addView(fields)

        rows.addView(settingsCard)
    }

    private fun addCustomFormat(value: CurrencyFormat, parent: LinearLayout, visible: Boolean) {
        val container = column().apply {
            setPadding(0, dp(8), 0, 0)
            visibility = if (visible) View.VISIBLE else View.GONE
        }
        customFormat = container

        container.addView(label(getString(R.string.custom_format), 16, text, true))

        symbol = input("", value.symbol, false)
        decimal = input("", value.decimalSeparator.toString(), false)
        grouping = input(
            "",
            if (value.groupingSeparator == '\u0000') "" else value.groupingSeparator.toString(),
            false
        )
        digits = input("", value.fractionDigits.toString(), true)

        container.addView(inputRow(getString(R.string.currency_symbol), symbol, 6))
        container.addView(inputRow(getString(R.string.decimal_separator_label), decimal, 8))
        container.addView(inputRow(getString(R.string.thousands_separator_label), grouping, 8))
        container.addView(inputRow(getString(R.string.decimal_places), digits, 8))
        container.addView(label(getString(R.string.symbol_placement), 14, text, true), top(10))

        val posGroup = radios()
        symbolPosition = posGroup
        addRadio(posGroup, getString(R.string.before_amount), "$1,234.56", !value.symbolAfter)
        addRadio(posGroup, getString(R.string.after_amount), "1.234,56 $", value.symbolAfter)
        container.addView(posGroup)

        parent.addView(container)
    }


    private fun addCurrencySettings() {
        val current = store.currencyFormat()
        val money = card()
        money.addView(label(getString(R.string.currency_format), 17, text, true))
        val note = label(
            getString(R.string.currency_region_note),
            13,
            muted,
            false
        )
        note.setPadding(0, dp(3), 0, dp(8))
        money.addView(note)

        currencyChoices = radios()
        currencyChoices.let { safeChoices ->
            addRadio(
                safeChoices,
                getString(R.string.us_dollar),
                "$1,234.56",
                isFormat(current, "$", false, '.', ',', 2)
            )
            addRadio(
                safeChoices,
                getString(R.string.euro),
                "€1.234,56",
                isFormat(current, "€", false, ',', '.', 2)
            )
            addRadio(
                safeChoices,
                getString(R.string.british_pound),
                "£1,234.56",
                isFormat(current, "£", false, '.', ',', 2)
            )
            addRadio(
                safeChoices,
                getString(R.string.japanese_yen),
                "¥1,235",
                isFormat(current, "¥", false, '.', ',', 0)
            )
            val custom = !isPreset(current)
            addRadio(
                safeChoices,
                getString(R.string.custom_format),
                getString(R.string.custom_format_summary),
                custom
            )

            money.addView(safeChoices)
            addCustomFormat(current, money, custom)

            safeChoices.setOnCheckedChangeListener { group, _ ->
                val selected = selectedIndex(group)
                customFormat.visibility = if (selected == 4) View.VISIBLE else View.GONE
                refreshBudgetFormat(
                    if (selected < 4) {
                        presetFormat(selected)
                    } else {
                        customFormatPreview()
                    }
                )
                if (!restoringDraft && selected < 4) {
                    store.saveCurrencyFormat(presetFormat(selected))
                    if (currentPage == "money") pageEntry = captureDraft()
                }
                updateSaveButton()
            }

            rows.addView(money)
        }
    }

    private fun saveSection(page: String): Boolean {
        when(page) {
            "root" -> {
                val tax = parseDouble(taxInput.text.toString())
                val budget = parseBudget(budgetInput.text.toString(), budgetFormat)
                if (!tax.isFinite() || !tax.toFloat().isFinite() || tax < 0) {
                    taxInput.error = getString(R.string.invalid_tax_rate)
                    return false
                }
                if (!budget.isFinite() || !budget.toFloat().isFinite() || budget < 0) {
                    budgetInput.error = getString(R.string.invalid_budget)
                    return false
                }
                store.saveSettings(tax, budget)
            }
            "money" -> {
                val currency = selectedIndex(currencyChoices)
                val format = if(currency < 4) presetFormat(currency) else customFormatPreview()
                if (format.decimalSeparator == format.groupingSeparator && format.groupingSeparator != '\u0000') {
                    grouping.error = getString(R.string.different_separator_error)
                    grouping.requestFocus()
                    return false
                }
                refreshBudgetFormat(format)
                store.saveCurrencyFormat(format)
            }
            "entry" -> {
                store.saveQuickCentsEntry(selectedIndex(priceChoices) == 1)
                store.saveQuickEntry(selectedIndex(flowChoices) == 1)
                store.saveWeightUnit(arrayOf("lb", "kg", "oz", "g").getOrElse(selectedIndex(weightChoices)) { "lb" })
            }
            "appearance" -> {
                pendingAppearance = appearanceEditor.selection() ?: return false
                pendingAppearance.save(getSharedPreferences(PREFS, MODE_PRIVATE))
            }
        }
        return true
    }

    private fun captureDraft(): Bundle = Bundle().apply {
        val fields = listOf(taxInput, budgetInput, symbol, decimal, grouping, digits)
        fields.forEachIndexed { i, view -> putString("field_$i", view.text.toString()) }
        listOf(currencyChoices, symbolPosition, priceChoices, flowChoices, weightChoices).forEachIndexed { i, group -> putInt("choice_$i", selectedIndex(group)) }
        putString("budget_symbol", budgetFormat.symbol)
        putBoolean("budget_after", budgetFormat.symbolAfter)
        putInt("budget_decimal", budgetFormat.decimalSeparator.code)
        putInt("budget_group", budgetFormat.groupingSeparator.code)
        putInt("budget_digits", budgetFormat.fractionDigits)
        putString("theme", appearanceEditor.draft.theme)
        putInt("accent", appearanceEditor.draft.color)
        putString("hex", appearanceEditor.rawHex)
        putBoolean("custom_color_open", appearanceEditor.customExpanded)
    }

    private fun restoreDraft(draft: Bundle) {
        restoringDraft = true
        try {
        listOf(symbol, decimal, grouping, digits).forEachIndexed { i, view -> view.setText(draft.getString("field_${i+2}")) }
        listOf(currencyChoices, symbolPosition, priceChoices, flowChoices, weightChoices).forEachIndexed { i, group ->
            (group.getChildAt(draft.getInt("choice_$i")) as? RadioButton)?.isChecked = true
        }
        budgetFormat = CurrencyFormat(draft.getString("budget_symbol") ?: "$", draft.getBoolean("budget_after"), draft.getInt("budget_decimal").toChar(), draft.getInt("budget_group").toChar(), draft.getInt("budget_digits"))
        taxInput.setText(draft.getString("field_0"))
        budgetInput.setText(draft.getString("field_1"))
        pendingAppearance = Appearance(draft.getString("theme") ?: "midnight", draft.getInt("accent"))
        appearanceEditor.restore(pendingAppearance, draft.getString("hex") ?: "#7DD3FC")
        appearanceEditor.setCustomExpanded(draft.getBoolean("custom_color_open"))
        } finally { restoringDraft = false }
    }

    private fun presetFormat(id: Int): CurrencyFormat {
        if (id == 0) return CurrencyFormat("$", false, '.', ',', 2)
        if (id == 1) return CurrencyFormat("€", false, ',', '.', 2)
        if (id == 2) return CurrencyFormat("£", false, '.', ',', 2)
        return CurrencyFormat("¥", false, '.', ',', 0)
    }

    private fun customFormatPreview(): CurrencyFormat {
        val sym = symbol.text.toString().trim()
        val isAfter = selectedIndex(symbolPosition) == 1
        val dec = decimal.text.toString().trim().firstOrNull() ?: '.'

        // A literal space is a supported separator; only an empty field disables grouping.
        val groupText = grouping.text.toString()
        val group = if (groupText.isEmpty()) '\u0000' else groupText.first()

        val fracDigits = parseInt(digits.text.toString(), 2)

        return CurrencyFormat(sym, isAfter, dec, group, fracDigits)
    }

    private fun refreshBudgetFormat(format: CurrencyFormat) {
        val currentText = budgetInput.text.toString()
        val amount = parseBudget(currentText, budgetFormat)
        budgetFormat = format
        if (currentText.isNotBlank()) {
            budgetInput.setText(formatBudget(amount, format))
        }
    }

    private fun formatBudget(amount: Double, format: CurrencyFormat): String {
        val raw = String.format(Locale.US, "%." + format.fractionDigits + "f", amount)
        val point = raw.indexOf('.')
        var whole = if (point < 0) raw else raw.substring(0, point)
        val fraction = if (point < 0) "" else raw.substring(point + 1)
        if (format.groupingSeparator != '\u0000') {
            val grouped = StringBuilder()
            for (i in 0 until whole.length) {
                if (i > 0 && (whole.length - i) % 3 == 0) grouped.append(format.groupingSeparator)
                grouped.append(whole[i])
            }
            whole = grouped.toString()
        }
        val number = if (format.fractionDigits == 0) whole else whole + format.decimalSeparator + fraction
        return if (format.symbolAfter) number + format.symbol else format.symbol + number
    }

    private fun parseBudget(value: String?, format: CurrencyFormat): Double {
        if (value.isNullOrBlank()) return 0.0
        var raw = value.trim()

        val sym = format.symbol.orEmpty()
        if (sym.isNotEmpty()) {
            raw = raw.replace(sym, "")
        }

        val groupSep = format.groupingSeparator
        if (groupSep != '\u0000') {
            raw = raw.replace(groupSep.toString(), "")
        }

        val decSep = format.decimalSeparator
        if (decSep != '.') {
            raw = raw.replace(decSep, '.')
        }

        raw = raw.replace(Regex("[^0-9.]"), "")
        return parseDouble(raw)
    }

    private fun isPreset(v: CurrencyFormat): Boolean {
        return isFormat(v, "$", false, '.', ',', 2) || isFormat(
            v,
            "€",
            false,
            ',',
            '.',
            2
        ) || isFormat(v, "£", false, '.', ',', 2) || isFormat(v, "¥", false, '.', ',', 0)
    }

    private fun isFormat(
        v: CurrencyFormat,
        s: String?,
        after: Boolean,
        d: Char,
        g: Char,
        places: Int
    ): Boolean {
        return v.symbol == s && v.symbolAfter == after && v.decimalSeparator == d && v.groupingSeparator == g && v.fractionDigits == places
    }

    private fun radios(): RadioGroup {
        val g = RadioGroup(this)
        g.setOrientation(LinearLayout.VERTICAL)
        return g
    }

    private fun addRadio(group: RadioGroup, title: String, summary: String?, checked: Boolean) {
        val radio = RadioButton(this)
        radio.setId(View.generateViewId())
        val content = SpannableString(title + "\n" + summary)
        content.setSpan(
            RelativeSizeSpan(.76f),
            title.length + 1,
            content.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        radio.setText(content)
        radio.setTextSize(17f)
        radio.setTextColor(text)
        radio.setButtonTintList(ColorStateList.valueOf(appearance.readableAccent))
        radio.setPadding(0, dp(6), 0, dp(6))
        radio.setChecked(checked)
        group.addView(radio)
    }

    private fun selectedIndex(group: RadioGroup): Int {
        val selected = group.findViewById<View?>(group.getCheckedRadioButtonId())
        return if (selected == null) -1 else group.indexOfChild(selected)
    }

    private fun section(title: String?) {
        val v = label(title, 16, text, true)
        v.setPadding(0, dp(24), 0, dp(7))
        rows.addView(v)
    }

    private fun card(): LinearLayout {
        val l = column()
        l.setPadding(0, 0, 0, 0)
        val p = LinearLayout.LayoutParams(-1, -2)
        p.bottomMargin = dp(8)
        l.setLayoutParams(p)
        return l
    }

    private fun button(value: String?): Button {
        val b = Button(this)
        b.setText(value)
        b.setTextColor(text)
        b.setGravity(Gravity.START or Gravity.CENTER_VERTICAL)
        b.setBackgroundColor(Color.TRANSPARENT)
        b.setPadding(dp(8), dp(6), dp(8), dp(6))
        return b
    }

    private fun compactSaveButton(value: String): Button = Button(this).apply {
        text = value
        isAllCaps = false
        textSize = 12f
        minWidth = 0
        minimumWidth = 0
        minHeight = dp(48)
        minimumHeight = dp(48)
        gravity = Gravity.CENTER
        setTextColor(Appearance.onColor(appearance.color))
        // Compact visible surface, with the full 48dp touch target retained.
        background = android.graphics.drawable.InsetDrawable(GradientDrawable().apply {
            setColor(appearance.color)
        }, 0, dp(8), 0, dp(8))
        setPadding(dp(10), 0, dp(10), 0)
        layoutParams = LinearLayout.LayoutParams(-2, dp(48))
    }

    private fun column(): LinearLayout {
        val l = LinearLayout(this)
        l.setOrientation(LinearLayout.VERTICAL)
        return l
    }

    private fun inputRow(title: String, field: EditText, marginTop: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val name = label(title, 14, text, true)
        name.setPadding(0, 0, dp(12), 0)
        row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(field, LinearLayout.LayoutParams(dp(116), -2))
        val params = LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(marginTop)
        }
        row.layoutParams = params
        return row
    }

    private fun label(value: String?, size: Int, color: Int, bold: Boolean): TextView {
        val v = TextView(this)
        v.setText(value)
        v.setTextSize(size.toFloat())
        v.setTextColor(color)
        if (bold) v.setTypeface(null, Typeface.BOLD)
        return v
    }

    private fun input(hint: String?, value: String?, number: Boolean): EditText {
        val e = EditText(this)
        e.setHint(hint)
        e.setText(value)
        e.setSingleLine(true)
        e.setTextColor(text)
        e.setHintTextColor(muted)
        e.setPadding(dp(10), 0, dp(10), 0)
        val border = GradientDrawable()
        border.setColor(Color.TRANSPARENT)
        border.setStroke(dp(1), muted)
        border.setCornerRadius(dp(2).toFloat())
        e.setBackground(border)
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        return e
    }

    private fun top(margin: Int): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(-1, -2)
        p.topMargin = dp(margin)
        return p
    }

    private fun openUrl(url: String?) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun appVersion(): String? {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName
        } catch (e: Exception) {
            return ""
        }
    }

    private fun dp(value: Int): Int {
        return Math.round(value * getResources().getDisplayMetrics().density)
    }

    private fun parseInt(value: String?, fallback: Int): Int {
        val parsed = value?.trim()?.toIntOrNull() ?: return fallback
        return max(0, min(3, parsed))
    }

    private fun parseDouble(value: String?): Double {
        return value?.trim()?.toDoubleOrNull() ?: 0.0
    }


    private fun trimNumber(value: Double): String {
        return if (value == round(value)) value.toLong().toString() else value.toString()
    }

    companion object {
        private const val PREFS = "shopping_calc"
    }
}
